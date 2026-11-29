# Simon Says Showdown

Wireless two-player Simon Says game. LilyPad Arduino pods with a joystick, four coloured buttons, RFID, ultrasonic and tilt sensors report to a Java game over XBee. It has voice instructions, a Classic and a Showdown mode, and memory rounds.

COE421L Computer Systems Engineering Lab, American University of Sharjah. Section 01, Group 4.

## How it plays

Simon (the laptop) speaks an instruction and shows it on the big screen. Each player answers on their own pod, and the pod reports what they did and how fast.

| Sensor | What Simon can ask for |
| --- | --- |
| Joystick | Push up / down / left / right |
| Four coloured buttons | Press red / green / blue / yellow, once or twice |
| RFID reader | Scan your card |
| Ultrasonic sensor | Hold your hand low / in the middle / high |
| Accelerometer inside the pod | Tilt the pod left / right / forward / back |

If an instruction doesn't start with "Simon says", the right answer is to do nothing.

- **Classic** (1 player): 3 lives, one point per correct answer, top 10 leaderboard.
- **Showdown** (2 players): same instruction for both. Fastest correct answer +3, slower correct answer +1, wrong answer 0. First to 21 wins, or the leader after 20 rounds (a tie plays on until one round breaks it).
- **Memory rounds** every 5th round: Simon reads a sequence of 2 or 3 actions, and you repeat it from memory.
- Time limits shrink and trick instructions become more common every 5 rounds.

## Hardware (per pod)

LilyPad Arduino 328 · LilyPad XBee · 4 arcade buttons · RGB LED · passive buzzer · HC-SR04 · joystick · LilyPad accelerometer (ADXL335) · Parallax 125 kHz serial RFID reader · FTDI Basic (5 V) · USB power bank.

The laptop uses a third XBee on an XBee Explorer USB.

![Pod wiring](docs/pin-layout.png)

| Pin | Connects to | Pin | Connects to |
| --- | --- | --- | --- |
| RX | RFID SOUT | D10 | Buzzer |
| D2 | XBee DOUT | D11 | RFID ENABLE |
| D3 | XBee DIN (10k/20k divider) | D12 | Green button |
| D4 | Red button | A0, A1 | Joystick X, Y |
| D5, D6, D9 | RGB red, green, blue | A2, A3 | Accelerometer X, Y |
| D7, D8 | HC-SR04 TRIG, ECHO | A4, A5 | Blue, yellow buttons |

Power comes from the power bank through the pod's FTDI Basic, whose VCC and GND feed the breadboard's 5 V and GND rails. The breadboard is only a power strip: every signal wire runs straight from its LilyPad petal to the module.

The XBee radio and the accelerometer are 3.3 V parts. The LilyPad XBee board sits on 5 V and makes its own 3.3 V; the accelerometer takes its power from that board's 3.3v petal. D3 reaches the XBee's DIN through a 10 kΩ / 20 kΩ divider. Everything else runs on 5 V.

## Software design

The laptop program is plain Java, built around the **Observer** pattern, used twice:

- **Pods → game.** `XBeeLink` (or `SimulatedPods` for keyboard play) is the subject. Its reader thread turns each radio frame into a `PodMessage` and notifies its observers: the `GameController` and the `HeartbeatMonitor`.
- **Game → outputs.** `GameController` is the subject. Every change (new instruction, result, scores) is sent as a `GameUpdate` to its observers: the console display, the game window and the voice.

The game modes use the **Strategy** pattern: `GameController` holds a `ScoringStrategy`, either `ClassicScoring` or `ShowdownScoring`. Radio, heartbeat, game and window each run on their own thread; shared data is guarded with `synchronized`.

## Repository layout

```text
firmware/pod/        sketch both pods run (only the POD constant differs)
firmware/tests/      one test sketch per module (t1 to t8)
java/src/            the game (one class per file)
java/test/           console test drivers (RunAllTests)
java/lib/            jSerialComm, for the USB serial port
java/sounds/         clip list and scripts that generate the voice clips
java/SimonSim.jar    runnable game, simulator mode
java/SimonSays.jar   runnable game, real pods over the XBee
docs/                wiring diagram
```

## Getting started

### 1. Flash the pods

Open `firmware/pod/pod.ino` in the Arduino IDE. Set `#define POD_NUMBER` to `1` or `2` first: it picks the pod's name and its own tuning block (joystick axes, tilt fingerprints, hand-height zones). Pick Board **LilyPad Arduino** and Processor **ATmega328P**, then upload with the pod's FTDI Basic plugged onto the LilyPad's header.

**Unplug the RFID SOUT wire before every upload.** It shares the RX line with the FTDI.

New hardware? Run the module tests in `firmware/tests/` first. Each sketch's header says what a pass looks like.

### 2. Configure the XBees

The radios are Series 1 (802.15.4) XBees in AT mode, all on PAN ID `1171` at 9600 baud. Set them in XCTU, or with AT commands through the `t8_xbee_bridge` sketch.

| Radio | MY | DH / DL | Effect |
| --- | --- | --- | --- |
| Laptop | 1111 | 0 / FFFF | Broadcasts to both pods |
| Pod 1 | its own address | 0 / 1111 | Sends to the laptop |
| Pod 2 | 3333 | 0 / 1111 | Sends to the laptop |

### 3. Make the voice clips

See [`java/sounds/README.md`](java/sounds/README.md).

### 4. Build and run the game

Requires a JDK, version 11 or newer. The only library, jSerialComm, is already in `java/lib/` (see [`java/lib/README.md`](java/lib/README.md)).

Run every command from the `java/` folder, so the game finds `sounds/` and `leaderboard.txt`:

```bash
cd java
javac -cp lib/jSerialComm-2.10.4.jar -d bin src/*.java
javac -cp bin -d bin test/*.java
java -cp bin RunAllTests                                     # tests

java -cp bin:lib/jSerialComm-2.10.4.jar Main --sim           # simulator, no pods needed
java -cp bin:lib/jSerialComm-2.10.4.jar Main --sim --nogui   # simulator, console only
java -cp bin:lib/jSerialComm-2.10.4.jar Main --port COM5     # with the laptop XBee
```

On Windows, use `;` instead of `:` in `-cp`.

If `java` stops with `UnsupportedClassVersionError`, the classes in `bin/` were compiled by a newer JDK than the one running them (Eclipse, for example, may use its own newer JDK). Run the two `javac` lines again with the same JDK as `java`.

#### Running from the jars

Two ready-built jars sit in `java/`, so the game can be played without compiling. Start them from the `java/` folder too, with `lib/` and `sounds/` next to them:

```bash
cd java
java -jar SimonSim.jar                 # simulator, no pods needed
java -jar SimonSim.jar --nogui         # simulator, console only
java -jar SimonSays.jar --port COM5    # with the laptop XBee
```

`SimonSim.jar` starts at `SimMain`, which runs `Main` with `--sim` added in front, because a jar cannot pass arguments by itself. `SimonSays.jar` starts at `Main` and needs `--port`; without it, it prints the serial ports it can see. Both jars load jSerialComm from `lib/` through their manifest.

To rebuild the jars after changing the code (from `java/`):

```bash
javac --release 11 -cp lib/jSerialComm-2.10.4.jar -d build src/*.java
echo "Class-Path: lib/jSerialComm-2.10.4.jar" > manifest.txt
jar --create --file SimonSays.jar --manifest manifest.txt --main-class Main -C build .
jar --create --file SimonSim.jar --manifest manifest.txt --main-class SimMain -C build .
rm -rf build manifest.txt
```

`--release 11` keeps the jars runnable on any JDK from 11 up. The test drivers are left out of the jars. In the Windows Command Prompt, write the manifest with `echo Class-Path: lib/jSerialComm-2.10.4.jar> manifest.txt` (no quotes) and clean up with `rmdir /s /q build` and `del manifest.txt`.

#### Playing with the simulator

With `--sim`, both pods are played from the laptop. In the game window, press keys (keep the focus off the name fields; Enter in a name field or a click on a button gives it back):

| Action | Player 1 | Player 2 |
| --- | --- | --- |
| Joystick up / left / down / right | `W` `A` `S` `D` | `I` `J` `K` `L` |
| Press red / green / blue / yellow | `1` `2` `3` `4` | `7` `8` `9` `0` |
| Press a colour twice | Shift + `1`–`4` | Shift + `7`–`0` |
| Hand low / middle / high | `Z` `X` `C` | `N` `M` `,` |
| Tilt left / right / forward / back | `Q` `E` `R` `F` | `U` `O` `P` `;` |
| Scan card (joins in the lobby) | `T` | `Y` |

Shift + number assumes a US keyboard layout. In the console (also with `--nogui`), type the same actions as commands, for example `p1 joy up`, `p2 btn red 2`, `p1 tag`; `p1 off` and `p1 on` unplug and reconnect a pod. Type `help` for the full list.

In Eclipse, use File > Import > Existing Projects into Workspace and pick the `java/` folder. Its project file already sets `src` and `test` as source folders and adds the jar, and `Main` runs from `java/`, so `sounds/` and `leaderboard.txt` are found. Eclipse writes its classes to `java/bin`, the same folder as the commands above.

## Message protocol

Plain-text frames over XBee, for example:

```text
laptop → pods:   <ALL,GO,4000>   <ALL,SEQ,3,6000>   <P1,FB,G>
pods → laptop:   <P1,ACT,TILT,L,1240>   <P2,ACT,BTN,RED_2,610>   <P1,TIMEOUT>   <P1,HB>
```

Pods report what the player did and how many milliseconds after `GO` it happened. All judging and scoring happens in Java.

## Team

| Member | Area |
| --- | --- |
| Omar Matar | Pod hardware and embedded code |
| Ahmed Ahmed | ZigBee communication and RFID |
| Daniel Zakhari | Java game logic |
| Abdulla Shahin | GUI, sound, leaderboard and pod feedback |
