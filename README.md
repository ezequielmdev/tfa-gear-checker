# TFA Gear Checker

A **RuneLite** plugin by **CK8** that lets you inspect the equipped gear and recent chat messages of players applying to your party in **The Fractured Archive (Raids 4)**.

## How It Works

While forming a party in The Fractured Archive lobby, the plugin stays hidden until someone applies to your group, then automatically opens a compact side panel with one tab per applicant:

- **Automatic Applicant Tabs:** Detects players applying on the Fractured Archive party board and opens the side panel automatically when new applicants appear.
- **Live Gear Inspection:** Displays each player's visible equipped gear (Head, Cape, Amulet, Weapon, Body, Offhand, Legs, Gloves, and Boots) with item icons and names, updating live as they swap gear in the lobby.
- **Automatic `[Freeze]` Tag:** Automatically adds `[Freeze]` next to a player's name when they call out in public chat that they will be freezing (e.g., *"ill freeze"*, *"im freeze"*, *"can freeze"*, *"frz"*).
- **Recent Chat Messages:** Shows each player's last public chat messages below their gear list in ascending order (`[0]` to `[4]`) so you can easily see what role or gear they mentioned.
- **Manual Check:** Right-click any player in the lobby and choose **Check Gear** to inspect them in a tab at any time.

## Configuration

- **Check Applicants / Check Party Members:** Choose whether to show tabs for party applicants, accepted party members, or both.
- **Auto-Open Side Panel:** Automatically opens the side panel whenever a player applies to your party.
- **Hide Panel on Board Close:** Hides the side panel automatically when you close the party board.
- **Right-Click Check Gear:** Adds a **Check Gear** option to players' right-click menu (optionally restricted to the TFA lobby).
- **Show Empty Slots & Chat Message Slots:** Customize whether empty equipment slots are shown and how many recent chat messages to display.
- **Highlight Key TFA Items:** Optionally highlights important raid weapons and gear in gold.

## License

BSD 2-Clause License — see [LICENSE](LICENSE).
