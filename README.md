# Gemini Android Agent (source project)

This is a native Android prototype targeting Android 15 / API 35. It uses Gemini 2.5 Flash function calling and an embedded localhost MCP-style JSON-RPC tool endpoint backed by an Android AccessibilityService.

## Build APK
Open this folder in Android Studio (JDK 17; Android SDK 35), allow Gradle sync, then run:
`gradle :app:assembleDebug`
APK output: `app/build/outputs/apk/debug/app-debug.apk`

A GitHub Actions workflow is included to build the debug APK in a hosted Android build environment. Push this project to a GitHub repository and run the workflow.

## Setup
1. Install the APK.
2. Open it and tap **Enable Android Accessibility**.
3. In Android Accessibility settings, enable **Gemini Android Agent**.
4. Create a Gemini API key in Google AI Studio and enter it in the app.
5. Enter a harmless test task, e.g. "Open Settings and tell me the visible headings."

## Architecture
- `MainActivity`: prompt and execution UI.
- `GeminiAgent`: Gemini API adapter and bounded tool-calling loop (20 steps).
- `LocalMcpServer`: local JSON-RPC endpoint on 127.0.0.1:8765, exposing `tools/list` and `tools/call`.
- `AgentAccessibilityService`: screen inspection and Android UI actions.

## Important limitations / safety
- This is a prototype, not a production-hardened agent.
- Accessibility automation is limited by Android, app UI structure, permissions, and protected screens.
- `input_text` only types into a currently focused editable field.
- `tap_text` uses exact visible text matching.
- The localhost MCP endpoint is an embedded, minimal MCP-style implementation, not a full general-purpose remote MCP server.
- API keys are entered per run and are not deliberately persisted by the app. Do not share APKs containing your API key.
- The agent stops after 20 tool steps. Sensitive actions must remain user-controlled; review all actions. The prompt instructs Gemini to request approval for sensitive operations, but this prototype does not yet implement a robust separate approval UI.
- Do not use for payments, financial activity, account changes, or irreversible actions.
- Android may restrict background execution; keep the app available during automation.

## Privacy
The task prompt, screen text returned by Accessibility, and tool results are sent to the Gemini API to generate the next action. Review Google's Gemini API data handling terms before use.
