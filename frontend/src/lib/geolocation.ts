export type Coordinates = { latitude: number; longitude: number }

/** Where the device is. The browser asks the user first, so call this only after a click. No other service is involved. */
export function getOwnLocation(): Promise<Coordinates> {
  return new Promise((resolve, reject) => {
    if (!navigator.geolocation) return reject(new Error("This browser cannot find your location. Enter it yourself or leave it empty."))
    navigator.geolocation.getCurrentPosition(
      // 6 decimals are about 10 centimetres
      ({ coords }) => resolve({ latitude: Number(coords.latitude.toFixed(6)), longitude: Number(coords.longitude.toFixed(6)) }),
      ({ code, PERMISSION_DENIED }) =>
        reject(new Error(`${code === PERMISSION_DENIED ? "The browser may not use your location." : "Your location was not found."} Enter it yourself or leave it empty.`)),
      { enableHighAccuracy: true, timeout: 10_000 },
    )
  })
}
