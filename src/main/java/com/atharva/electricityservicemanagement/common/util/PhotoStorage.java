package com.atharva.electricityservicemanagement.common.util;

import com.atharva.electricityservicemanagement.common.exception.BadRequestException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.UUID;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.INVALID_PHOTO;
import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.NOT_FOUND;

//Stores photos in a local folder that is not public. Only a controller with a permission check may return them
@Component
public class PhotoStorage {
    //every file of these types starts with the same bytes
    private static final String JPEG_START="ffd8ff";
    private static final String PNG_START="89504e470d0a1a0a";

    private final Path directory;

    public PhotoStorage(@Value("${app.photos.directory}") String directory){
        this.directory=Path.of(directory).toAbsolutePath().normalize();
    }

    //the name and the type sent by the client are not trusted: the name is generated, the type is read from the content
    public String createFileName(String folder,MultipartFile photo){
        return folder+"/"+UUID.randomUUID()+findExtension(photo);
    }

    public void save(String fileName,MultipartFile photo){
        Path file=resolve(fileName);
        try{
            Files.createDirectories(file.getParent());
            photo.transferTo(file);
        }catch (IOException e){
            throw new UncheckedIOException("Could not save a photo",e);
        }
    }

    public Resource load(String fileName){
        Resource photo=new FileSystemResource(resolve(fileName));
        if(!photo.exists()){
            throw new NotFoundException(NOT_FOUND);
        }
        return photo;
    }

    //a name such as "../../secret" must not lead out of the photo folder
    private Path resolve(String fileName){
        Path file=directory.resolve(fileName).normalize();
        if(!file.startsWith(directory)){
            throw new NotFoundException(NOT_FOUND);
        }
        return file;
    }

    private String findExtension(MultipartFile photo){
        String start;
        try(InputStream content=photo.getInputStream()){
            start=HexFormat.of().formatHex(content.readNBytes(8));
        }catch (IOException e){
            throw new UncheckedIOException("Could not read an uploaded photo",e);
        }
        if(start.startsWith(JPEG_START)){
            return ".jpg";
        }
        if(start.equals(PNG_START)){
            return ".png";
        }
        throw new BadRequestException(INVALID_PHOTO);
    }
}
