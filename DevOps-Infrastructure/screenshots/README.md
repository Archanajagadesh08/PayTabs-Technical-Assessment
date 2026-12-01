# Screenshot evidence checklist

Save genuine screenshots of your own test results in this folder. Suggested evidence:

1. `01-linux-users-and-groups.png` — `id adminuser` and `id appuser`.
2. `02-ssh-hardening.png` — effective `sshd -T` settings and successful SSH key login as `adminuser`.
3. `03-ufw-status.png` — `sudo ufw status verbose` showing TCP 22, 80 and 443.
4. `04-nginx-website.png` — website rendered in a browser at `http://localhost` or successful `curl -I` response.
5. `05-nginx-logs.png` — custom access log entries and error log check.
6. `06-node-exporter-metrics.png` — metrics endpoint and systemd service metrics.
7. `07-healthcheck.png` — output of `/usr/local/bin/healthcheck.sh`.
8. `08-troubleshooting.png` — stopped Nginx state and recovered HTTP 200 response.
9. `09-docker-container.png` — `docker ps`, `docker port nginx`, and `docker inspect` restart policy.
10. `10-docker-webpage.png` — browser at `http://localhost:8080`.

Do not fabricate or edit terminal output. Avoid screenshots that expose passwords, private keys, tokens or unrelated personal information.
