import { z } from "zod"
import type { Level } from "@/features/places/places"
import { choiceSchema } from "@/lib/validation"

/** The visible boxes must be chosen, the others may stay empty */
export function placeSchema(levels: readonly Level[]) {
  const getRule = (level: Level) => (levels.includes(level) ? choiceSchema : z.string())
  return z.object({ stateId: getRule("state"), districtId: getRule("district"), cityId: getRule("city"), areaId: getRule("area") })
}
