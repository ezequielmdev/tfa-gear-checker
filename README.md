# TFA Gear Checker

A RuneLite plugin for **The Fractured Archive (Raids 4)** modeled after *Raid Party Gear Checker*.

## Features
- **Automatic TFA Party Board Detection**: Reads applicants (and optionally accepted party members) from The Fractured Archive Party Details board (`InterfaceID.TFA_PARTYDETAILS`) and displays each player as a clean tab in the RuneLite side panel.
- **Auto-Show & Auto-Open on Apply**: Stays hidden when no one is applying, and automatically appears and opens the side panel as soon as a player applies to your party.
- **Live Equipped Gear Inspection**: Shows each player's visible equipped gear (Head, Cape, Amulet, Weapon, Body, Offhand, Legs, Gloves, Boots) with item icons and names, updating live as they swap gear in the lobby.
- **Ascending Chat Message History**: Displays each player's recent public chat messages (`[0]`..`[4]`) below their gear list.
- **Right-Click `Check Gear`**: Right-click any player in the TFA lobby to inspect their gear in a tab manually.

## Development
```powershell
.\gradlew.bat test build
.\gradlew.bat runCk8
```
