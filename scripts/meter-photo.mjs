// Draws a simple picture of a meter with its number as a PNG file. So the demo needs no real photos.
import { crc32, deflateSync } from "node:zlib"

const WIDTH = 480
const HEIGHT = 320
// Every digit is 3 points wide and 5 points high
const DIGITS = ["111101101101111", "010110010010111", "111001111100111", "111001111001111", "101101111001001", "111100111001111", "111100111101111", "111001010010010", "111101111101111", "111101111001111"]

function chunk(type, data) {
  const content = Buffer.concat([Buffer.from(type), data])
  const length = Buffer.alloc(4)
  length.writeUInt32BE(data.length)
  const checksum = Buffer.alloc(4)
  checksum.writeUInt32BE(crc32(content))
  return Buffer.concat([length, content, checksum])
}

export function createMeterPhoto(reading, number) {
  // One byte at the start of every line (no filter), then red, green and blue for every point
  const pixels = Buffer.alloc((WIDTH * 3 + 1) * HEIGHT)
  const fill = (x, y, width, height, color) => {
    for (let row = y; row < y + height; row++) for (let column = x; column < x + width; column++) pixels.set(color, row * (WIDTH * 3 + 1) + 1 + column * 3)
  }
  const shade = 12 * number // the second photo is a little darker
  fill(0, 0, WIDTH, HEIGHT, [168 - shade, 160 - shade, 148 - shade]) // wall
  fill(60, 30, 360, 260, [60, 66, 74]) // edge of the meter
  fill(68, 38, 344, 244, [226 - shade, 229 - shade, 232 - shade]) // meter
  fill(95, 80, 290, 90, [24, 30, 38]) // display
  fill(95, 215, 290, 10, [150, 156, 164]) // wheel
  fill(225 + 30 * number, 215, 24, 10, [190, 40, 40])
  const text = String(reading).padStart(6, "0")
  for (let index = 0; index < 6; index++) {
    for (let point = 0; point < 15; point++) {
      if (DIGITS[text[index]][point] === "1") fill(112 + index * 44 + (point % 3) * 10, 100 + Math.floor(point / 3) * 10, 10, 10, [240, 200, 90])
    }
  }
  const header = Buffer.alloc(13)
  header.writeUInt32BE(WIDTH, 0)
  header.writeUInt32BE(HEIGHT, 4)
  header.set([8, 2, 0, 0, 0], 8) // 8 bits per colour, RGB
  return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk("IHDR", header), chunk("IDAT", deflateSync(pixels)), chunk("IEND", Buffer.alloc(0))])
}
