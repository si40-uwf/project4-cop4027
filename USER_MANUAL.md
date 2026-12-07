# Network Horse Race — User Manual

## Group Members
- Josiah Jones
- Shajeed Islam

## Application Overview
Network Horse Race is a multiplayer Java application that allows multiple clients to connect to a shared horse race. Players can select horses, watch the race, and compete to win. The server manages horse selections, race timing, movement, and results.

## Entry Points
- **Server:** `cop4027.serverside.Server`
- **Client:** `cop4027.project4.App`

## Requirements
- JDK 21
- Eclipse IDE
- Maven
- JavaFX dependencies included in the Maven project

## Running the Application

### Starting the Server
1. Open the project in Eclipse.
2. Locate `Server.java` in `cop4027.serverside`.
3. Right-click the file.
4. Select **Run As → Java Application**.
5. Leave the server running while clients connect.

### Starting a Client
1. Locate `App.java` in `cop4027.project4`.
2. Right-click the file.
3. Select **Run As → Java Application**.
4. Repeat this process to launch additional client windows.

## Server Connection
- Default server address: `localhost`
- Default TCP port: `55002`
- Communication uses persistent TCP connections and UTF-8 messages.

## How to Play
1. Connect to the server by launching the client.
2. Select an available horse using **Select Horse**.
3. Use **Watch Only** to spectate without selecting a horse.
4. Use **Start Race** to begin the race early or wait for the 20-second countdown.
5. Watch the six horses compete.
6. View the winning horse and elapsed race time.
7. Select **New Race** after the race finishes to begin another round.

Players can change their horse selection before the race starts. Each horse can only be selected by one player at a time.

## Implemented Features
- Multiple connected clients sharing one race.
- Six independent horse lanes.
- Shared 20-second countdown.
- Manual race start.
- Exclusive horse selection and switching.
- Watch Only functionality.
- Live horse movement and ownership updates.
- Winner and elapsed-time display.
- New Race functionality.
- Disconnected player selection release during the waiting phase.

## Known Limitations
No additional limitations documented at this time.
