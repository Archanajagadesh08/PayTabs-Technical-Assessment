
#!/bin/bash

set -u

echo "======================================"
echo "          SERVER HEALTH REPORT"
echo "======================================"

echo "Hostname       : $(hostname)"
echo "Uptime         : $(uptime -p)"

# Calculate CPU usage over a one-second interval
read -r _ u1 n1 s1 i1 w1 irq1 sirq1 st1 _ < /proc/stat
idle1=$((i1 + w1))
total1=$((u1 + n1 + s1 + i1 + w1 + irq1 + sirq1 + st1))

sleep 1

read -r _ u2 n2 s2 i2 w2 irq2 sirq2 st2 _ < /proc/stat
idle2=$((i2 + w2))
total2=$((u2 + n2 + s2 + i2 + w2 + irq2 + sirq2 + st2))

cpu_usage=$(awk -v t1="$total1" -v t2="$total2" \
    -v i1="$idle1" -v i2="$idle2" \
    'BEGIN {
        dt=t2-t1
        di=i2-i1
        if (dt > 0) printf "%.1f%%", (dt-di)*100/dt
        else print "N/A"
    }')

# Calculate memory usage
memory_usage=$(awk '
    /MemTotal:/ {total=$2}
    /MemAvailable:/ {available=$2}
    END {
        if (total > 0)
            printf "%.1f%%", (total-available)*100/total
        else print "N/A"
    }' /proc/meminfo)

# Calculate disk usage
disk_usage=$(df -P / | awk 'NR==2 {print $5}')

echo "CPU Usage      : $cpu_usage"
echo "Memory Usage   : $memory_usage"
echo "Disk Usage     : $disk_usage"

echo
echo "--------------------------------------"
echo "SERVICES"
echo "--------------------------------------"

# Convert systemd service status into Running/Stopped
nginx_state=$(systemctl is-active nginx 2>/dev/null || true)

if [[ "$nginx_state" == "active" ]]; then
    nginx_status="Running"
else
    nginx_status="Stopped"
fi

echo "Nginx          : $nginx_status"

echo
echo "--------------------------------------"
echo "TOP 5 MEMORY CONSUMING PROCESSES"
echo "--------------------------------------"

# Display only the top five process names
ps -eo comm= --sort=-%mem | head -n 5

echo
echo "======================================"
echo "        HEALTH CHECK COMPLETED"
echo "======================================"
