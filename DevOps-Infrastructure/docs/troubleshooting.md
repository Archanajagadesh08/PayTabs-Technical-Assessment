# Network and Service Troubleshooting Report

## Problem statement

The hosted website was reported as inaccessible. A controlled failure was created in the Ubuntu WSL 2 lab by stopping the Nginx host service. Before the test, `curl -I http://paytabs.local` returned `HTTP/1.1 200 OK`.

## Investigation performed

### 1. Confirm local network stack

Command:

```bash
ping -c 4 127.0.0.1
```

Observed result: 4 packets transmitted, 4 received, 0% packet loss. The loopback interface responded, indicating that local IP networking was functioning.

### 2. Test the website

Command:

```bash
curl --max-time 5 http://paytabs.local
```

Observed result during the controlled failure:

```text
curl: (7) Failed to connect to paytabs.local port 80: Couldn't connect to server
```

### 3. Check whether a process was listening on port 80

Command:

```bash
sudo ss -tulpn | grep ':80'
```

Observed result: no matching listener was returned.

### 4. Inspect service state

Command:

```bash
sudo systemctl status nginx --no-pager
```

Observed result: `Active: inactive (dead)`.

### 5. Inspect service logs

Command:

```bash
sudo journalctl -u nginx -n 20 --no-pager
```

Observed result: systemd recorded the Nginx stop operation and reported that the service deactivated successfully. No startup/configuration failure was indicated in the captured log lines.

## Root cause

The Nginx service was stopped during the controlled outage test. No process was listening on TCP port 80, so the HTTP client could not establish a connection. The loopback network itself was still responding.

## Resolution

Restart the service:

```bash
sudo systemctl start nginx
```

## Validation after recovery

Command:

```bash
curl -I http://paytabs.local
```

Observed result: `HTTP/1.1 200 OK`, with `Server: nginx/1.24.0 (Ubuntu)`.

## Troubleshooting conclusion

The failure was isolated to the web-server service rather than the local network. Checking connectivity, listening sockets, systemd status and journal logs identified the stopped service. Starting Nginx restored website access.
