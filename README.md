# TikTok Android Client

Kotlin + Jetpack Compose starter app with a generic Monid MCP Streamable HTTP client.

## Stack

- Android Gradle Plugin 9.0.0
- Gradle wrapper distribution: 9.1.0
- Kotlin Compose compiler plugin 2.2.10
- Jetpack Compose Material 3
- OkHttp 5
- Android SDK 36 / min SDK 26

## Build

Use JDK 17 or newer and Android SDK 36. The repository includes the Gradle wrapper distribution configuration; if the wrapper launcher is not present in your checkout, generate it with:

```bash
gradle wrapper --gradle-version 9.1.0
./gradlew assembleDebug
```

## Monid integration

The app connects to `https://mcp.monid.ai/v1` using MCP Streamable HTTP, performs `initialize`, then dynamically requests `tools/list` and `tools/call`. Tool names and schemas are discovered at runtime rather than hard-coded.

1. Authorize your Monid account using OAuth as described in the [Monid MCP quickstart](https://monid.ai/docs/guide/quickstart-mcp).
2. Paste an access token into Discover for the current app session.
3. Discover tools, select one, provide JSON arguments, and run it.

The token is kept in memory only and is not persisted. This starter intentionally does not embed a Monid API key or implement a mobile OAuth client registration. For production, register a native OAuth client and use Authorization Code + PKCE with the provider's published OAuth metadata. Do not ship a shared workspace token in the APK.

The For You screen currently uses local sample cards; connect the discovered Monid tools to a feed-specific backend/tool once the desired content source and response schema are selected.

References: [Monid SKILL.md](https://monid.ai/SKILL.md), [MCP quickstart](https://monid.ai/docs/guide/quickstart-mcp).
