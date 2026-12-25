# Remote access server, client and control API

MPM can run the MIDI network server and the official SonoBus application on the server side,
and can launch SonoBus and query a remote MPM server on the client side. Settings are stored in
`networking/remote-access.yml` in the MPM user data folder with two sections: `server` and
`client`.

## Managed session

Remote access is represented by a **`ManagedSession`**: a unique active session at any time,
created by `POST /api/v1/server/start` or by `Server > Start server`, and destroyed by stop.

| Scope | Created by | Reachable synthesizers |
|-------|------------|------------------------|
| `ALL` | `Networking > Start server` in the menu | every synthesizer of the server device library |
| `GRANTED` | `POST /api/v1/server/start` | only the synthesizers listed in `grantedSynths` |

There is never more than one active `ManagedSession`. Starting while one is already running
returns `409 Conflict`. To change the session name, password or scope, stop the session and start
a new one: there is no hot password rotation endpoint.

## Menus

`Networking` menu:

| Action | Behaviour |
|--------|-----------|
| `Start client` / `Stop client` | Start/stop the client side: query the MPM server and activate the granted synthesizers as remote devices; in `STANDALONE` mode also launch SonoBus with the `client` settings, in `VST` mode show the connection details for the SonoBus plug-in |
| `Client settings...` | Edit the `client` settings, including the SonoBus mode (`STANDALONE` or `VST`) and the optional SonoBus executable path (`Locate...`) |
| `Start server` / `Stop server` | Start/stop a manual `ManagedSession` (`ALL` scope) with the `server` settings |
| `Server settings...` | Edit the `server` settings, including the optional SonoBus executable path (`Locate...`) |

Starting a server or client never opens a settings dialog: the dialog is only used to edit and
save the configuration first. Server and client modes are mutually exclusive: stop the active
mode before starting the other one (the REST API also rejects `/server/start` while a client
session is running with `409 Conflict`). If the client cannot reach the MPM server, MPM reports
"Server is not listening yet. Please retry later." instead of a raw connection timeout.

If SonoBus exits unexpectedly (crash or manual window close), MPM stops the corresponding
remote access side and updates the menu state: the client closes its remote device overrides and
the server stops its `ManagedSession` and MIDI network server.

## Server settings (`server` section)

Only `mpmHost` and `mpmPort` are entered by the user; the other ports and the connection address are derived:

| Field | Default | Description |
|-------|---------|-------------|
| `mpmHost` | empty | Public host name or IP address that clients use to reach this MPM server; required in `PRIVATE` SonoBus mode |
| `mpmPort` | `10192` | TCP and UDP port of the MPM MIDI network server (1 to 65533) |
| `apiPort` (derived) | `mpmPort + 1` | TCP port of the HTTP control API, listening on all interfaces (LAN only) |
| `sonoBusUdpPort` (derived) | `mpmPort + 2` | UDP audio port, applied in headless and non-headless mode |
| `sonoBusServerMode` | `PUBLIC` | `PUBLIC` uses `aoo.sonobus.net:10998`; `PRIVATE` uses `<mpmHost>:10999` in direct mode and `127.0.0.1:10999` through the WebSocket tunnel in `WEBSOCKET` mode |
| `transport` | `DIRECT` | Server transport: `DIRECT` (also serves `/mpm`) or `WEBSOCKET` (publish `/mpm` through Cloudflare; with `PRIVATE` SonoBus mode, all SonoBus traffic is tunnelled) |
| `sessionName` | empty | SonoBus group name for a manual start; required |
| `password` | empty | Session password used by MPM and SonoBus for a manual start |
| `launchSonoBus` | `true` | Launch SonoBus with the server |
| `sonoBusHeadless` | `false` | Must be `false` in `PRIVATE` mode: the embedded AOO server on port 10999 only exists when the SonoBus window runs |
| `sonoBusUsername` | `MPM` | Displayed SonoBus user name |
| `sonoBusExecutable` | empty | Optional explicit path to `SonoBus.exe` (also editable with `Locate...` in `Server settings...`) |
| `sonoBusSetupFile` | empty | Optional base `.sonobus` setup (ASIO driver and stereo ports) |

Before a non-headless SonoBus launch, MPM temporarily writes `UseUdpPort = mpmPort + 2` into the
SonoBus startup settings file and backs it up in `networking/sonobus-user-settings.backup`. The
setup file in `networking/` uses the same port, so SonoBus does not restart its AOO server and the
embedded connection server stays available in `PRIVATE` mode. The original settings are restored
when SonoBus stops.

## Client settings (`client` section)

A client only needs the MPM server host, its port, the session name and the session password:

| Field | Default | Description |
|-------|---------|-------------|
| `mpmHost` | empty | Host name or IP address of the MPM server |
| `mpmPort` | `10192` | TCP and UDP port of the MPM MIDI network server (1 to 65533) |
| `sonoBusUdpPort` (derived) | `mpmPort + 2` | UDP audio port |
| `sonoBusServerMode` | `PUBLIC` | `PUBLIC` uses `aoo.sonobus.net:10998`; `PRIVATE` uses `<mpmHost>:10999` |
| `sessionName` | empty | Session name entered by the client |
| `password` | empty | Session password used by MPM and SonoBus |
| `sonoBusMode` | `STANDALONE` | `STANDALONE` launches the SonoBus application; `VST` leaves the audio to the SonoBus plug-in in the user's DAW and only shows the connection details |
| `sonoBusUsername` | `MPM Client` | Displayed SonoBus user name |
| `sonoBusHeadless` | `true` | Run client SonoBus without its window (standalone mode only) |
| `sonoBusExecutable` | empty | Optional explicit path to `SonoBus.exe` (standalone mode only, also editable with `Locate...` in `Client settings...`) |
| `sonoBusSetupFile` | empty | Optional base `.sonobus` setup (standalone mode only) |

In `VST` mode MPM does not launch SonoBus and does not generate a `.sonobus` file: the SonoBus plug-in
cannot load setup files (SonoBus disables Load Setup/Save Setup outside the standalone application).
MPM instead shows a share link
`http://go.sonobus.net/sblaunch?s=<server>&g=<group>&p=<password>` that can be pasted in the plug-in
Connect page (Ctrl+N, then the paste button) to fill the server, group and password. The parameter
values are fully percent-encoded so the server address and credentials do not appear in clear in the
URL; SonoBus decodes the standard `%XX` escapes. The user name,
the receive-only mute (M or Ctrl+M) and, optionally, the specific UDP port (`mpmPort + 2`) are entered
in the plug-in.

## Session discovery protocol (TCP)

The client discovers the synthesizers to activate with one TCP exchange on the MPM MIDI port
(`10192`), using the existing message framing. `QUERY_SESSION` and `SESSION_CONFIG` carry no
`networkId`; existing message types keep their wire ordinals and format.

1. The client sends `QUERY_SESSION`:
   - `version` (`uint8`, currently `1`)
   - `password` (UTF-8 string, uint16 length prefix)
   - `sessionName` (UTF-8 string, uint16 length prefix)
2. The server authenticates the password, checks that `sessionName` matches the active
   `ManagedSession`, and replies with `SESSION_CONFIG` on the same socket, then closes it:
   - `version` (`uint8`)
   - `status` (`uint8`: `OK`, `AUTHENTICATION_FAILED`, `SESSION_MISMATCH`, `SESSION_NOT_ACTIVE`, `UNSUPPORTED_VERSION`)
   - `errorMessage` (UTF-8 string)
   - `sessionName` (UTF-8 string)
   - `deviceCount` (`uint16`) followed by `deviceCount` device names (UTF-8 strings)
3. When the status is `OK`, the device list is the effective scope of the `ManagedSession`:
   every library synthesizer for `ALL`, only `grantedSynths` for `GRANTED`.
4. The response also carries `sonoBusServer`, the direct SonoBus connection server endpoint
   (`host:port`) the client must use in `PRIVATE` SonoBus mode. It is empty when SonoBus is
   disabled, uses the public AOO server, or when no public endpoint could be determined.

   The server resolves this endpoint only in direct mode: the `server.sonoBusPublicHost`
   setting wins when set (IP address, DDNS hostname, optionally with a port); otherwise MPM
   detects its public IPv4 address (cached for a few minutes) and appends port `10999`. The
   client applies the endpoint as a non-persisted runtime override; when the field is empty it
   keeps deriving `<mpmHost>:10999`. In full WebSocket mode (see below) no endpoint is advertised
   and the client never falls back to a direct SonoBus connection.

UDP is only used for time-critical MIDI events; configuration never travels over UDP.

### Client device activation

For every device name received in `SESSION_CONFIG`:

- if the device is absent from the local library, MPM logs a warning and ignores it;
- if present, MPM overrides its MIDI input and output ports **in memory only** to
  `<mpmHost>:<mpmPort>:<DeviceName>` with the session password, ignoring any local MIDI port
  configured for that synthesizer, even if the client owns the same synth;
- the MIDI router and device states are refreshed so the synthesizer is available through the
  remote MPM server.

On disconnect (`Stop client`, a new session or application shutdown), the original local device
definitions are restored and the cached remote ports are closed. No `-user.yml` file is modified.

The bottom-right red indicator lights while a remote client session is active, like the server
indicator. When the server ends the `ManagedSession`, it sends `CLOSE_SESSION` on every active
remote channel before closing the sockets. The client treats this as a graceful close, not as a
network loss: it does not reconnect, restores the local devices, stops its SonoBus process, turns
the indicator off and shows "Your session has been gracefully closed by the server."

While the remote session is active, the activated synthesizers are **locked** in
`Devices > Devices ports...` (padlock icon): their MIDI ports cannot be edited, their remote
access cannot be changed, and saving the dialog skips them so the local `-user.yml` keeps the
real local ports. They become editable again as soon as the client is stopped.

## Running without the public SonoBus server

The standalone SonoBus application embeds an AOO connection server on port **10999** when its
window is open. In the reservation scenario:

1. Server `mpmHost` is the public host name (for example `phonic-garden.serverpit.com`),
   `sonoBusServerMode` is `PRIVATE` and `sonoBusHeadless` is `false`.
2. MPM starts SonoBus with `-c <mpmHost>:10999`; SonoBus connects to its own embedded server
   through the public host name so the returned peer address is reachable by remote clients,
   and creates the group `sessionName` with `password`. The router must support TCP and UDP
   NAT loopback (hairpin); MPM fails fast when the public endpoint is not reachable from the
   server itself.
3. The client leaves `sonoBusServer` empty: MPM derives `<mpmHost>:10999`.
4. Ports to allow on the server: `10192` TCP+UDP (MPM MIDI), `10999` TCP+UDP (SonoBus
   connection server), `55207` UDP (audio). The control API port `10193` stays on the LAN.

Because the embedded connection server belongs to the SonoBus process, a new reservation starts
a new `ManagedSession` with a new password and (if needed) restarts SonoBus empty, so the old
password cannot reconnect. This works with a fixed session name such as `phonic-garden`.

For a non-commercial session between friends, both sides can keep
`sonoBusServer=aoo.sonobus.net:10998`: one side creates the group with the chosen name and
password, the other side uses the same credentials. If the name is already used with another
password, MPM detects `wrong password` in the SonoBus log and warns the user.

## How MPM launches SonoBus

MPM invokes the installed SonoBus application with:

```text
SonoBus.exe [-q] -l <generated setup> -c <host:port> -n <username> -g <session> -p <password>
```

The local UDP port is stored in `ExtraState/@UseUdpPort` of the plugin state. In standalone client
mode MPM generates two distinct setup files in the `networking/` folder of its data folder so server
and client settings never mix:

- `networking/sonobus-mpm-server.sonobus` for the server (sends audio to the client);
- `networking/sonobus-mpm-client.sonobus` for the client (receive-only: `mastsendmute=1.0`, all
  send audio sources disabled, receive enabled).

Each file is derived from `sonoBusSetupFile`, the mode-specific generated file if it exists,
the user's `SonoBus.settings`, or the bundled default setup. In headless mode MPM forces
`UseUdpPort` to `sonoBusUdpPort`.

In non-headless mode (the server hosting the embedded connection server on port 10999), MPM
writes `UseUdpPort="0"` in the generated setup: loading a setup with a different UDP port makes
SonoBus call `cleanupAoo()`, which also stops the embedded AOO server without restarting it, so
the GUI can no longer connect to its embedded connection server on port 10999. With `0`,
`setUseSpecificUdpPort()` is a no-op and SonoBus keeps its active UDP port (the one from its
settings, or its system-assigned port) while the embedded server stays alive. SonoBus output and errors are appended to
`logs/sonobus-server.log` for the server and `logs/sonobus-client.log` for the client.

Connection errors reported after launch are detected from the new lines of this log (using the
file offset recorded before starting SonoBus): `wrong password` means the session name already
exists with another password; `couldn't connect` means the embedded or remote connection server
is unreachable; `couldn't bind UDP socket` means the audio port is already used. MPM reports
these to the user and exposes them in `sonoBus.lastError`.

### Missing SonoBus

If the executable cannot be found in the usual installation folders or `PATH`, MPM opens a
dialog offering to open `https://sonobus.net` or to locate `SonoBus.exe` manually. The selected
path is saved in the corresponding `server` or `client` section (`sonoBusExecutable`). The
control API returns an error message containing the download URL and the `sonoBusExecutable`
setting name.

## OpenAPI contract

The contract lives in `src/main/resources/openapi/mpm-remote-control-api.yaml`. The Maven build
generates the `RemoteControlApi` interface and models; the HTTP controller implements that
interface.

The API is started with MPM and listens on all interfaces on TCP port 10193
(`http://<host>:10193/api/v1`). It is intended for the local network and has no authentication.
It is only used by the server side; the client never uses it.

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/api/v1/server` | Current status of the `ManagedSession`, MPM server and SonoBus (scope, granted synths) |
| `POST` | `/api/v1/server/start` | Create a `GRANTED` `ManagedSession`; `sessionName`, `password` and a non-empty `grantedSynths` list are required; returns `409` if already running |
| `POST` | `/api/v1/server/stop` | End the `ManagedSession` and stop the MPM server and SonoBus |
| `GET` | `/api/v1/synths` | Independent read of the MPM device library; works whether a session is running or not |

Example:

```bash
curl http://127.0.0.1:10193/api/v1/synths

curl -X POST http://127.0.0.1:10193/api/v1/server/start \
  -H "Content-Type: application/json" \
  -d '{
        "sessionName": "phonic-garden",
        "password": "reservation-secret",
        "mpmPort": 10192,
        "sonoBusUdpPort": 55207,
        "grantedSynths": ["Mininova", "Summit"]
      }'

curl http://127.0.0.1:10193/api/v1/server

curl -X POST http://127.0.0.1:10193/api/v1/server/stop
```

## Optional MPM over HTTP (WebSocket, no UDP)

The historical **direct** transport remains the default: one TCP socket and one UDP socket per
remote synthesizer (`transport: DIRECT`). It gives the lowest latency but requires the MPM
server to be reachable directly, so its public IP is known to the clients.

The optional **MPM over HTTP** transport replaces UDP with a single reliable WebSocket per MPM
server, multiplexing every synthesizer session by `networkId`. It is intended for Cloudflare's
free HTTP proxy and Cloudflare Tunnel: the origin IP is hidden, no inbound port is opened on the
MPM side and the client only needs outgoing HTTPS (443). It is not a datagram transport:
WebSocket is reliable and ordered, so in lossy conditions it behaves like the TCP fallback of
the direct mode (retransmission and head-of-line blocking). It is suitable for remote control,
patch editing and SysEx backups; the direct TCP+UDP mode stays preferable for live playing on a
degraded network. Cloudflare's free plan offers neither WebTransport/HTTP-3 datagrams nor
Spectrum UDP.

### Server side

When the MPM MIDI network server runs, MPM enables a raw binary WebSocket handler on the
embedded HTTP server at path `/mpm` (port `apiPort = mpmPort + 1`, default `10193`). The handler
is a Spring WebSocket endpoint; the protocol itself is the same binary `NetworkMessage` codec
used by TCP and UDP. Only `/mpm` must be published publicly: **never expose the `/api/v1`
control API path**, which has no authentication.

Example `cloudflared` ingress (named tunnel, free plan):

```yaml
tunnel: <tunnel-uuid>
credentials-file: <path-to-credentials.json>
ingress:
  - hostname: mpm.example.com
    path: ^/mpm$
    service: http://127.0.0.1:10193
  - service: http_status:404
```

Then keep the origin firewall closed to inbound `10192`/`10193` if only the tunnel mode is used;
the direct mode requires opening `10192` TCP+UDP and exposes the origin IP.

### Client side

In `remote-access.yaml`, configure the WebSocket endpoint separately from the direct port so the
SonoBus UDP port derivation (`mpmPort + 2`) stays unchanged:

```yaml
client:
  mpmHost: "direct.example.com"
  mpmPort: 10192
  transport: WEBSOCKET
  webSocketHost: "mpm.example.com"   # empty = same host as mpmHost
  webSocketPort: 443
  webSocketPath: "/mpm"
  webSocketTls: true                 # wss://; false for ws:// local tests
```

The Client Settings dialog exposes the same fields: transport `Direct (TCP+UDP)` or
`MPM over HTTP (WebSocket, no UDP)`, WebSocket host, port, path and TLS.

In WebSocket mode the client opens **one** WebSocket for all the synthesizers of the server. An
`OPEN_SESSION` is sent per `networkId`; the shared connection is reference-counted and closed
when the last remote port closes. If the WebSocket is lost, the transport reconnects once and
reopens every active session; a server `CLOSE_SESSION` remains a graceful close per session.
`QUERY_SESSION` discovery uses the same WebSocket endpoint.

### Full WebSocket tunnel (SonoBus over the same WebSocket)

With `transport: WEBSOCKET` **and** `sonoBusServerMode: PRIVATE` on both server and client, MPM
tunnels the whole SonoBus protocol (TCP control, UDP control, chat and audio) on the same
WebSocket as the MPM MIDI protocol. The client then only connects to Cloudflare and to
`127.0.0.1`: the server public IP is never advertised nor used, and no inbound port
(`10192`, `10994`, `10999`, `55207`) has to be opened.

Server side (`Server Settings` has the same `Transport` choice as the client):

- MPM binds the SonoBus connection server to `127.0.0.1:10999` (`-c 127.0.0.1:10999`) and does
  not resolve or advertise its public IPv4; the embedded-server check stays local and the NAT
  loopback (hairpin) check is skipped.
- `SESSION_CONFIG` carries `sonoBusTunnel = true` and an empty `sonoBusServer`.

Client side:

- MPM starts an embedded equivalent of SonoBusTunnel: it listens on `127.0.0.1:12000` TCP+UDP
  (`sonoBusTunnelLocalPort`) and allocates local UDP relay ports from `12001`
  (`sonoBusTunnelPeerPort`, `sonoBusTunnelMaxPeerPorts` = 32) for each announced AOO peer.
- SonoBus standalone is launched with `-c 127.0.0.1:12000`; in VST mode the share link also
  points to `127.0.0.1:12000`. AOO `/aoo/client/peer/join` messages are rewritten so chat and
  audio datagrams always go to the local relay ports.
- The client SonoBus UDP port is derived as `sonoBusTunnelPeerPort + sonoBusTunnelMaxPeerPorts`
  (12033 by default) instead of `mpmPort + 2` (10194). The server SonoBus still uses
  `mpmPort + 2`; if the client used the same port, the server-side SonoBus would see the
  client local address as `127.0.0.1:10194`, its own socket, select it as the peer and send
  its own chat/audio to itself instead of through the tunnel. In VST mode the plug-in must be
  given the same tunnel UDP port (displayed in the connection details).
- If the server does not advertise `sonoBusTunnel`, the client fails with a clear error instead
  of falling back to the direct endpoint.

Multiplexing protocol and behaviour:

- One WebSocket per client session carries both protocols. MPM messages start with a
  `NetworkMessageType` ordinal (0..6); tunnel frames start with the `ST` magic
  (`'S' 'T'`, version 1, type, flowId, payload), so incoming binary frames are demultiplexed
  without changing the MPM wire format.
- Before any other tunnel frame, the client sends a tunnel `HELLO` frame carrying the session
  name and password; the server enables the tunnel only for valid credentials and answers
  `ERROR` otherwise.
- A tunnel session never closes the shared WebSocket. The client only sends a WebSocket ping
  when no traffic (MPM or SonoBus) has been observed for 30 s, well below Cloudflare's ~100 s
  idle timeout; continuous audio or MIDI therefore suppresses the ping.
- The tunnel has its own application-level heartbeat (`PING`/`PONG` frames): the client sends a
  tunnel `PING` whenever it has not sent any tunnel frame for 10 s (so a client that only
  receives audio still proves it is alive); the server answers `PONG`. The server closes any
  tunnel session with no inbound frame for ~45 s. This releases the underlying TCP connection
  to the embedded SonoBus connection server (`127.0.0.1:10999`) and prevents ghost peers when a
  client disappears behind Cloudflare.
- The client settings carry a stable `clientId` (auto-generated UUID, persisted in
  `remote-access.yaml`) sent in the tunnel `HELLO`. When a client reconnects with the same
  `clientId`, the server immediately evicts its previous tunnel session (closing its SonoBus
  TCP connection and WebSocket) before opening the new one.
- Server-side WebSocket sends are queued per session and written by a dedicated virtual thread;
  a slow or dead client can no longer block a MIDI listener thread inside a WebSocket write.
  The client hub also closes a connection whose keepalive ping gets no pong/activity within
  10 s.
- All frames are sent through one per-session queue/writer. Audio/chat tunnel datagrams
  (`PEER_*`, `UDP_CTRL`) are queued with a higher priority than MPM messages and tunnel TCP
  chunks (FIFO order is preserved within each priority class), tunnel TCP chunks are 4 KiB and
  TCP_NODELAY is enabled to limit head-of-line blocking. WebSocket is still reliable and
  ordered, so a single large MPM SysEx message can delay audio; the direct mode remains
  available when lowest latency is required.
- Client Settings exposes an **Audio jitter buffer** profile: `Live` (manual 20 ms, low latency,
  dropouts possible), `Recording` (manual 150 ms, latency tolerated, no dropouts), `Auto` and
  `Auto+` (SonoBus automatic modes starting at 20 ms). For the SonoBus standalone client MPM
  writes `defnetbuf` (seconds) and `defnetauto` (0 Off/manual, 1 Auto-Increase for `Auto+`,
  2 Auto-Full for `Auto`) into the generated setup; the temporary SonoBus user settings file
  has its per-peer cache (`PeerStateCacheMap`) cleared during the MPM launch so cached peer
  jitter settings cannot override these defaults. For the VST plug-in, the connection dialog
  only reminds the user that the
  jitter buffer is configured per participant in the plug-in (Manual, Auto or Auto+); the
  choice remains personal.

Settings summary:

```yaml
server:
  transport: "WEBSOCKET"
  mpmPort: 10192
  sonoBusServerMode: "PRIVATE"
  sonoBusHeadless: false
  launchSonoBus: true
client:
  mpmHost: "mpm.phonic-garden.com"
  transport: "WEBSOCKET"
  webSocketPort: 443
  webSocketPath: "/mpm"
  webSocketTls: true
  sonoBusServerMode: "PRIVATE"
  # optional advanced tunnel settings (defaults shown)
  sonoBusTunnelLocalPort: 12000
  sonoBusTunnelPeerPort: 12001
  sonoBusTunnelMaxPeerPorts: 32
  sonoBusTunnelAdvertiseHost: "127.0.0.1"
  # stable client id, auto-generated and persisted on first load
  clientId: "xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"
```

`sonoBusServerMode: PUBLIC` keeps using `aoo.sonobus.net` on both sides and is not tunneled.

### Implementation notes

- `midi-workshop-api` owns the abstractions: `NetworkConnection` / `NetworkServerConnection`
  on the server, `MidiTransport` / `MidiSession` with `RawTransport` and `WebSocketTransport`
  on the client, and the WebSocket SPI (`MidiWebSocketServerFactory`,
  `MidiWebSocketClientFactory`, `MidiWebSocketSession`, `MidiWebSocketListener`). It has no
  Spring or Java-WebSocket dependency.
- `midi-preset-manager` provides the Spring WebSocket adapters (server handler mapped on
  `/mpm`, client via `StandardWebSocketClient`). No CLI adapter is provided yet.
- `midi-preset-manager` also embeds the SonoBus tunnel (`com.hypercube.mpm.sonobus.tunnel`):
  SLIP/OSC AOO `peer/join` rewriting, local peer relay sockets and the server-side relay. The
  client hub (`app.websocket.MpmWebSocketHub`) owns the single physical WebSocket and
  demultiplexes MPM and tunnel frames; `SonoBusTunnelClientService` and
  `SonoBusTunnelServerService` attach the two ends. No external tunnel process or jar is used.
