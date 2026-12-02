# Teamcraft — Fabric

Teamcraft is a Minecraft Fabric mod project for Minecraft Java 26.3.

## Current progress

The current development version supports:

- Creating a team with `/teamcraft create <name>`.
- Requesting to join a team with `/teamcraft join <name>`; server administrators with the game-master permission can join directly without approval.
- Suggesting existing team names while typing the join command.
- Notifying online team members when a player requests to join their team.
- Viewing pending join requests with `/teamcraft requests`.
- Approving pending join requests (including for offline players) with `/teamcraft approve <playerName>`, with name suggestions.
- Leaving a team with `/teamcraft leave`.
- Listing team names with `/teamcraft list`.
- Changing the team's name and color with `/teamcraft modify name <new-name>` and `/teamcraft modify color <color>` (owner only).
- Showing a colored `[team name]` prefix before a player's chat message.
- Saving team data and join requests to the world; requests expire after five minutes when checked by a new request, listing, or approval.

Team deletion commands are not implemented yet.

## Development

Open this folder in VSCodium. From its integrated PowerShell terminal, start the development client with:

```powershell
.\gradlew.bat runClient
```

Build the mod jar with:

```powershell
.\gradlew.bat build
```

The jar is created in `build/libs`.

## Project links

- GitHub: https://github.com/xSpletti312x/Teamcraft
- Issues: https://github.com/xSpletti312x/Teamcraft/issues
