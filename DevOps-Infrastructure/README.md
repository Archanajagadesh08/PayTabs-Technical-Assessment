# PayTabs — DevOps & Infrastructure Lab

## 1. Project objective

This project provisions, secures, monitors, troubleshoots, and documents a Linux-based web-server environment. It also demonstrates deploying Nginx in Docker.

> **Environment note:** This implementation was built and validated in Ubuntu 24.04.5 LTS running under WSL 2 on a Windows host. Docker commands use Docker Desktop's WSL integration. This is a practical lab environment, not a dedicated internet-facing production server.

## 2. Environment and components

| Component | Implementation | Validation |
|---|---|---|
| Linux | Ubuntu 24.04.5 LTS on WSL 2 | `cat /etc/os-release`, `uname -a` |
| Administrative account | `adminuser` in `sudo` group | `id adminuser`, `sudo -l` |
| Application account | `appuser`, no sudo membership | `id appuser` |
| SSH | OpenSSH server; Ed25519 public-key login | `systemctl status ssh`, key-login test |
| Firewall | UFW; inbound allow-list for TCP 22, 80, 443 | `sudo ufw status verbose` |
| Host web server | Nginx 1.24.0 (Ubuntu package) | `systemctl status nginx`, `curl -I http://paytabs.local` |
| Monitoring agent | Prometheus Node Exporter 1.7.0 (Ubuntu package) | `curl http://localhost:9100/metrics` |
| Automation | `/usr/local/bin/healthcheck.sh` | `sudo /usr/local/bin/healthcheck.sh` |
| Container runtime | Docker Desktop Engine 29.8.2 through WSL integration | `docker info` |
| Container web server | `nginx:latest`, host port 8080 to container port 80 | `docker ps`, `curl http://localhost:8080` |

## 3. Architecture

```mermaid
flowchart TB
    U[User / Browser / curl]
    W[Windows host with WSL 2]
    L[Ubuntu 24.04.5 lab environment]
    H[Nginx host service :80]
    S[Static website: /var/www/paytabs-site]
    E[Node Exporter :9100]
    M[CPU, memory, filesystem, network and uptime metrics]
    D[Docker Desktop Engine]
    C[Nginx container :80]

    U -->|http://localhost or paytabs.local :80| W
    W --> L
    L --> H
    H --> S
    U -->|http://localhost:8080| D
    D -->|8080:80 port mapping| C
    L --> E
    E --> M
```

The host Nginx service and the containerized Nginx service are separate demonstrations. Host Nginx serves the custom static website on port 80. Docker Nginx serves its default welcome page on port 8080, mapped to port 80 inside the container. Node Exporter exposes metrics locally on port 9100.

## 4. Installation and configuration

### 4.1 Install packages

```bash
sudo apt update
sudo apt upgrade -y
sudo apt install -y nginx openssh-server rsyslog ufw curl wget git vim net-tools traceroute htop unzip
sudo apt install -y libpam-pwquality libpwquality-tools
sudo apt install -y prometheus-node-exporter
```

### 4.2 User management

```bash
sudo adduser adminuser
sudo adduser appuser
sudo usermod -aG sudo adminuser
id adminuser
id appuser
```

`adminuser` is the administrative account and belongs to the `sudo` group. `appuser` is a separate non-administrative account for application ownership or service tasks.

### 4.3 Password policy

Password quality settings are stored in `/etc/security/pwquality.conf` and enforced through the PAM `pam_pwquality.so` entry in `/etc/pam.d/common-password`.

```ini
minlen = 12
minclass = 3
maxrepeat = 3
dictcheck = 1
usercheck = 1
```

Password aging is configured for both requested accounts:

```bash
sudo chage -M 90 -m 1 -W 7 adminuser
sudo chage -M 90 -m 1 -W 7 appuser
sudo chage -l adminuser
sudo chage -l appuser
```

This sets a 90-day maximum password age, a one-day minimum age, and a seven-day warning period.

### 4.4 SSH key authentication and hardening

An Ed25519 key pair was generated for the lab operator. The public key was installed in `/home/adminuser/.ssh/authorized_keys`; the private key remains in the operator's home directory and is **not** included in this repository.

Example key generation and login test:

```bash
mkdir -p ~/.ssh && chmod 700 ~/.ssh
ssh-keygen -t ed25519 -C "paytabs-devops-lab" -f ~/.ssh/paytabs_devops_ed25519
ssh -i ~/.ssh/paytabs_devops_ed25519 -o IdentitiesOnly=yes adminuser@localhost
```

The SSH hardening drop-in is `/etc/ssh/sshd_config.d/00-paytabs-hardening.conf`:

```text
PermitRootLogin no
PasswordAuthentication no
KbdInteractiveAuthentication no
PubkeyAuthentication yes
UsePAM yes
```

Validate and reload after changing SSH configuration:

```bash
sudo sshd -t
sudo systemctl reload ssh
sudo sshd -T | grep -E 'permitrootlogin|passwordauthentication|kbdinteractiveauthentication|pubkeyauthentication'
```

SSH key login as `adminuser` was tested successfully after hardening. Local `sudo` continues to use the account password; disabling SSH password authentication does not disable local sudo password prompts.

### 4.5 Firewall

UFW is configured with deny-by-default inbound traffic and allow-by-default outbound traffic. The allowed inbound TCP ports are 22, 80 and 443.

```bash
sudo ufw default deny incoming
sudo ufw default allow outgoing
sudo ufw allow 22/tcp
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw --force enable
sudo ufw status verbose
```

Port 443 is allowed by the firewall, but this lab does **not** configure a TLS certificate or an HTTPS Nginx virtual host. Node Exporter's port 9100 is not added to the UFW inbound allow-list.

### 4.6 Nginx website hosting

The host website document root is `/var/www/paytabs-site`, with `index.html` as the homepage. The website source is included at `website/index.html`, and the Nginx virtual-host configuration is included at `configs/nginx-site.conf`.

Key configuration values:

- Hostname: `paytabs.local`
- Listen port: TCP 80
- Document root: `/var/www/paytabs-site`
- Access log: `/var/log/nginx/paytabs_access.log`
- Error log: `/var/log/nginx/paytabs_error.log`

The hostname mapping was added to the Ubuntu `/etc/hosts` file:

```text
127.0.0.1 paytabs.local
```

Enable and validate the site:

```bash
sudo ln -s /etc/nginx/sites-available/paytabs-site /etc/nginx/sites-enabled/paytabs-site
sudo nginx -t
sudo systemctl reload nginx
curl http://localhost
curl http://paytabs.local
```

The server IP test was also completed using the address returned by `hostname -I`. In this WSL 2 lab the address observed was `172.28.75.1`.

Inspect logs:

```bash
sudo tail -n 10 /var/log/nginx/paytabs_access.log
sudo tail -n 10 /var/log/nginx/paytabs_error.log
```

Successful test requests were recorded as HTTP `200` entries in the custom access log. The error log was empty during validation.

### 4.7 Node Exporter monitoring

Node Exporter was installed from the Ubuntu package repository and enabled as a systemd service:

```bash
sudo apt install -y prometheus-node-exporter
sudo systemctl enable --now prometheus-node-exporter
sudo systemctl status prometheus-node-exporter --no-pager
sudo ss -lntp | grep 9100
curl -s http://localhost:9100/metrics | head
```

The endpoint exposed the following metric families during validation:

- `node_cpu_seconds_total` — CPU time by CPU and mode
- `node_memory_MemAvailable_bytes` — available memory
- `node_filesystem_avail_bytes` — available filesystem capacity
- `node_network_receive_bytes_total` and `node_network_transmit_bytes_total` — network traffic counters
- `node_boot_time_seconds` — system boot time, used to derive uptime
- `node_systemd_unit_state` — state of systemd services

The systemd collector was verified for `nginx.service`, `ssh.service` and `rsyslog.service`; each showed `state="active"` with value `1` at the time of testing.

Example checks:

```bash
curl -s http://localhost:9100/metrics | grep '^node_cpu_seconds_total' | head
curl -s http://localhost:9100/metrics | grep '^node_memory_MemAvailable_bytes'
curl -s http://localhost:9100/metrics | grep '^node_filesystem_avail_bytes' | head
curl -s http://localhost:9100/metrics | grep '^node_network_receive_bytes_total' | head
curl -s http://localhost:9100/metrics | grep 'node_systemd_unit_state' | grep -E 'nginx.service|ssh.service|rsyslog.service'
```

Node Exporter metrics were verified directly over localhost. Prometheus and Grafana dashboards are optional bonus items in the assessment and are not included in this implementation.

### 4.8 Health-check automation

The reusable health-check script is provided as `healthcheck.sh`. The deployed copy is `/usr/local/bin/healthcheck.sh`.

```bash
sudo chmod +x /usr/local/bin/healthcheck.sh
sudo /usr/local/bin/healthcheck.sh
bash -n /usr/local/bin/healthcheck.sh
```

It reports hostname, uptime, sampled CPU utilization, memory utilization, root filesystem usage, Nginx state, and the five processes with the highest memory use.

### 4.9 Docker Nginx deployment

Docker Desktop WSL integration provides the Docker Engine to the Ubuntu distribution. The `achu1708` Linux account was added to the `docker` group so Docker commands can run without `sudo` in a refreshed login shell.

```bash
docker --version
docker info
docker run -d --name nginx -p 8080:80 nginx
docker update --restart unless-stopped nginx
docker ps
docker port nginx
docker logs --tail 20 nginx
curl http://localhost:8080
```

Validated deployment details:

- Container name: `nginx`
- Image: `nginx:latest`
- Port mapping: host TCP 8080 to container TCP 80
- Restart policy: `unless-stopped`
- HTTP response: Docker Nginx welcome page returned successfully
- Container logs: Nginx startup messages and an HTTP `200` request were present

The Docker group grants privileges effectively equivalent to root access on the Docker host. Add users to this group only when they are trusted administrators.
### Docker Concepts

**1. Docker Image**

An image is a read-only template containing the application, required dependencies and configuration. The `nginx:latest` image provides the Nginx web server and its default configuration.

**2. Docker Container**

A container is a running instance of a Docker image. In this project, the container named `nginx` runs the Nginx web server in an isolated environment.

**3. Port Mapping**

The command `-p 8080:80` maps port 8080 on the host machine to port 80 inside the container. Users access the containerized website through `http://localhost:8080`.

**4. Container Logs**

Docker captures the container's standard output and error streams. The command `docker logs nginx` displays the container logs, which help troubleshoot startup and application issues.

**5. Restart Policies**

The `unless-stopped` restart policy automatically restarts the container when it stops unexpectedly or Docker restarts, unless the container was explicitly stopped by the user.

## 5. Troubleshooting demonstration

A controlled Nginx outage was simulated and recovered. See [`docs/troubleshooting.md`](docs/troubleshooting.md) for the problem statement, investigation commands, observed evidence, root cause, resolution and validation.

## 6. Security controls summary

- Separate `adminuser` and `appuser` accounts.
- Sudo membership granted only to `adminuser` among the two created assessment accounts.
- PAM password quality checks configured; password aging set to 90 days.
- SSH public-key authentication enabled; direct root SSH login and SSH password authentication disabled.
- UFW inbound default policy set to deny; only TCP 22, 80 and 443 allowed.
- Node Exporter port 9100 was not opened in UFW.
- The SSH private key is not stored in this repository.

## 7. Validation summary

| Test | Observed result |
|---|---|
| SSH daemon | Active and running |
| SSH key login as `adminuser` | Successful after SSH hardening |
| SSH effective settings | Root login `no`; password auth `no`; public key auth `yes` |
| UFW | Active; TCP 22, 80, 443 allowed inbound |
| Nginx host website | `curl` to localhost, `paytabs.local` and lab IP returned HTML |
| Nginx headers | HTTP `200 OK` |
| Nginx access log | Successful requests recorded |
| Node Exporter | Active; metrics endpoint responded on port 9100 |
| Service metrics | Nginx, SSH and rsyslog active states exposed |
| Health-check script | Executed successfully; `bash -n` returned exit code 0 |
| Troubleshooting | Deliberate Nginx stop caused connection failure; restart restored HTTP 200 |
| Docker Nginx | Container running; `8080:80` mapping; HTTP response successful |
| Docker restart policy | `unless-stopped` verified by `docker inspect` |

## 8. WSL 2 lab limitations and production considerations

- WSL 2 is a development/lab environment. Host firewalling, routing, IP addressing, service lifecycle and external reachability can differ from a dedicated Ubuntu server or cloud VM.
- The `paytabs.local` hosts-file entry was added inside Ubuntu. Windows applications may require a separate Windows hosts-file entry to resolve that hostname; `http://localhost` is the straightforward Windows browser check.
- UFW configuration was validated inside Ubuntu. It does not by itself prove that the service is reachable from the public internet through the Windows host and WSL virtual network.
- TCP 443 is allowed by UFW, but HTTPS/TLS is not configured in this lab.
- Node Exporter metrics were checked locally. Prometheus and Grafana dashboards were not installed; they are bonus items in the assessment.
- For production, use a dedicated server or cloud VM, TLS certificates, restricted management access, central metrics collection, alerting, backups, and a hardened deployment pipeline.

## 9. Repository contents

```text
DevOps-Infrastructure/
├── README.md
├── healthcheck.sh
├── website/
│   └── index.html
├── configs/
│   ├── nginx-site.conf
│   ├── ssh-hardening.conf
│   ├── pwquality.conf
│   └── ufw-rules.txt
├── docs/
│   ├── architecture.mmd
│   └── troubleshooting.md
└── screenshots/
    └── README.md
```

Screenshots in this folder document the implementation and validation of the DevOps project. Do not include private SSH keys, passwords, tokens or other secrets.