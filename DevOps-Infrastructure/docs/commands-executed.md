# DevOps Infrastructure — Commands Executed

This document records the main installation, configuration and validation commands used for the PayTabs DevOps Infrastructure assessment.

**Environment:** Ubuntu 24.04.5 LTS on WSL 2  
**Container runtime:** Docker Desktop with WSL integration

> Commands are grouped by task for readability. Run commands requiring administrative privileges with `sudo`. Commands involving SSH keys, passwords or user creation require appropriate interactive input.

## 1. Linux System Information and Package Installation

```bash
cat /etc/os-release
uname -a

sudo apt update
sudo apt upgrade -y

sudo apt install -y nginx openssh-server rsyslog ufw curl wget git vim net-tools traceroute htop unzip
sudo apt install -y libpam-pwquality libpwquality-tools
sudo apt install -y prometheus-node-exporter
```

## 2. User Management

```bash
sudo adduser adminuser
sudo adduser appuser

sudo usermod -aG sudo adminuser

id adminuser
id appuser
sudo -l
```

## 3. Password Policy

Password quality configuration:

```bash
sudo nano /etc/security/pwquality.conf
```

Password aging:

```bash
sudo chage -M 90 -m 1 -W 7 adminuser
sudo chage -M 90 -m 1 -W 7 appuser

sudo chage -l adminuser
sudo chage -l appuser
```

## 4. SSH Key Authentication and Hardening

Generate an Ed25519 key pair:

```bash
mkdir -p ~/.ssh
chmod 700 ~/.ssh

ssh-keygen -t ed25519 -C "paytabs-devops-lab" -f ~/.ssh/paytabs_devops_ed25519
```

Configure SSH hardening:

```bash
sudo nano /etc/ssh/sshd_config.d/00-paytabs-hardening.conf
```

Validate and reload SSH:

```bash
sudo sshd -t
sudo systemctl reload ssh

sudo sshd -T | grep -E 'permitrootlogin|passwordauthentication|kbdinteractiveauthentication|pubkeyauthentication'

sudo systemctl status ssh
```

Test key-based login:

```bash
ssh -i ~/.ssh/paytabs_devops_ed25519 -o IdentitiesOnly=yes adminuser@localhost
```

## 5. Firewall Configuration

```bash
sudo ufw default deny incoming
sudo ufw default allow outgoing

sudo ufw allow 22/tcp
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp

sudo ufw --force enable
sudo ufw status verbose
```

## 6. Nginx Web Server Configuration

Configure the website and virtual host:

```bash
sudo mkdir -p /var/www/paytabs-site

sudo nano /etc/nginx/sites-available/paytabs-site

sudo ln -s /etc/nginx/sites-available/paytabs-site /etc/nginx/sites-enabled/paytabs-site

sudo nano /etc/hosts
```

Validate and reload Nginx:

```bash
sudo nginx -t
sudo systemctl enable nginx
sudo systemctl reload nginx
sudo systemctl status nginx
```

Test website access:

```bash
curl http://localhost
curl http://paytabs.local
hostname -I
```

Test using the Ubuntu server IP:

```bash
curl http://<server-ip>
```

Inspect Nginx logs:

```bash
sudo tail -n 10 /var/log/nginx/paytabs_access.log
sudo tail -n 10 /var/log/nginx/paytabs_error.log
```

## 7. Node Exporter Monitoring

```bash
sudo apt install -y prometheus-node-exporter

sudo systemctl enable --now prometheus-node-exporter
sudo systemctl status prometheus-node-exporter --no-pager

sudo ss -lntp | grep 9100

curl -s http://localhost:9100/metrics | head
```

Check individual metrics:

```bash
curl -s http://localhost:9100/metrics | grep '^node_cpu_seconds_total' | head

curl -s http://localhost:9100/metrics | grep '^node_memory_MemAvailable_bytes'

curl -s http://localhost:9100/metrics | grep '^node_filesystem_avail_bytes' | head

curl -s http://localhost:9100/metrics | grep '^node_network_receive_bytes_total' | head

curl -s http://localhost:9100/metrics | grep 'node_systemd_unit_state' | grep -E 'nginx.service|ssh.service|rsyslog.service'
```

## 8. Health-Check Automation

Make the script executable and validate its syntax:

```bash
sudo chmod +x /usr/local/bin/healthcheck.sh

bash -n /usr/local/bin/healthcheck.sh

sudo /usr/local/bin/healthcheck.sh
```

## 9. Docker Nginx Deployment

Check Docker installation:

```bash
docker --version
docker info
```

Deploy Nginx:

```bash
docker run -d --name nginx -p 8080:80 nginx

docker update --restart unless-stopped nginx
```

Verify container deployment:

```bash
docker ps
docker port nginx
docker logs --tail 20 nginx
docker inspect nginx
docker inspect -f '{{.HostConfig.RestartPolicy.Name}}' nginx
```

Test container website:

```bash
curl http://localhost:8080
```

## 10. Network and Service Troubleshooting

Check network connectivity:

```bash
ping -c 4 127.0.0.1
curl -I http://paytabs.local
```

Inspect listening ports:

```bash
sudo ss -tulpn
```

Inspect Nginx service:

```bash
sudo systemctl status nginx
sudo journalctl -u nginx -n 30 --no-pager
```

Simulate and recover an Nginx outage:

```bash
sudo systemctl stop nginx

curl -I http://paytabs.local
sudo ss -tulpn | grep ':80'

sudo journalctl -u nginx -n 30 --no-pager

sudo systemctl start nginx
sudo systemctl status nginx

curl -I http://paytabs.local
```

## 11. Final Validation

```bash
sudo ufw status verbose

sudo sshd -t
sudo nginx -t

sudo systemctl is-active nginx
sudo systemctl is-active ssh
sudo systemctl is-active rsyslog
sudo systemctl is-active prometheus-node-exporter

curl -I http://localhost
curl -s http://localhost:9100/metrics | head

sudo /usr/local/bin/healthcheck.sh

docker ps
curl -I http://localhost:8080
```

## Notes

- SSH private keys, passwords and other secrets must never be committed to the repository.
- The firewall allows inbound TCP ports 22, 80 and 443. HTTPS/TLS is not configured in this lab.
- Node Exporter was validated locally; Prometheus and Grafana dashboards are optional bonus work and were not installed.
- The environment uses Ubuntu under WSL 2, with Docker Desktop integration.
- IP addresses and service states can change between sessions.git status --short