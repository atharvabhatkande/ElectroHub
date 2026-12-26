package com.atharva.electricityservicemanagement.common.util;

import com.atharva.electricityservicemanagement.common.exception.BadRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

//turns the page, size, name and sortDirection parameters of a list request into a Pageable
public final class PageRequests {
    private static final int MAX_SIZE=100;

    private PageRequests(){
    }

    public static Pageable of(int page,int size,String sortField,String sortDirection){
        if(page<0 || size<1 || size>MAX_SIZE){
            throw new BadRequestException(INVALID_PAGE);
        }
        Sort sort=sortDirection.equalsIgnoreCase("asc")
                ? Sort.by(sortField).ascending()
                : Sort.by(sortField).descending();
        return PageRequest.of(page,size,sort);
    }

    //for lists with their own query, where an unknown sort field would fail inside the database
    public static Pageable of(int page,int size,String sortField,String sortDirection,List<String> allowedSortFields){
        if(!allowedSortFields.contains(sortField)){
            throw new BadRequestException(INVALID_SORT_FIELD);
        }
        return of(page,size,sortField,sortDirection);
    }

    public static Pageable of(int page,int size){
        return of(page,size,"id","asc");
    }
}
