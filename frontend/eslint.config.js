import reactHooks from "eslint-plugin-react-hooks"
import tseslint from "typescript-eslint"

export default tseslint.config(
  { ignores: ["dist"] },
  ...tseslint.configs.recommended,
  reactHooks.configs.flat.recommended,
  // Tokens must never appear in the browser console, so all logging is forbidden
  { rules: { "no-console": "error" } },
)
