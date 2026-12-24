# TikTok Android Client

A Kotlin + Jetpack Compose Android client with a modular Monid MCP integration.

## Requirements

- JDK 17+
- Android SDK 36
- Gradle wrapper 9.1.0

## Build

```bash
./gradlew assembleDebug
```

## Monid

The app connects to Monid's MCP Streamable HTTP endpoint (`https://mcp.monid.ai/v1`). Authenticate with OAuth and provide the resulting access token in the app's Monid settings. The app discovers available MCP tools at runtime; it does not hard-code a Monid endpoint catalog.

See https://monid.ai/SKILL.md and https://monid.ai/docs/guide/quickstart-mcp.
