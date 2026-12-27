//
// Created by maks on 19.06.2023.
//

#define _GNU_SOURCE

#include <errno.h>
#include <linux/limits.h>
#include <unistd.h>
#include <stdio.h>
#include <fcntl.h>
#include <stdlib.h>
#include <sched.h>
#include <string.h>
#include <ctype.h>

#define FREQ_MAX 64

static int bigcore_read_max_frequency(unsigned int cpu_core, unsigned long *frequency) {
    char path_buffer[PATH_MAX];
    char freq_buffer[FREQ_MAX];
    char *end = NULL;

    int path_length = snprintf(
        path_buffer,
        sizeof(path_buffer),
        "/sys/devices/system/cpu/cpu%u/cpufreq/cpuinfo_max_freq",
        cpu_core
    );
    if (path_length < 0 || (size_t) path_length >= sizeof(path_buffer)) {
        return 0;
    }

    int fd = open(path_buffer, O_RDONLY | O_CLOEXEC);
    if (fd < 0) {
        return 0;
    }

    ssize_t read_count = read(fd, freq_buffer, sizeof(freq_buffer) - 1);
    close(fd);

    if (read_count <= 0) {
        return 0;
    }

    freq_buffer[read_count] = '\0';
    errno = 0;
    unsigned long parsed = strtoul(freq_buffer, &end, 10);
    if (errno != 0 || end == freq_buffer || parsed == 0) {
        return 0;
    }
    while (*end != '\0' && isspace((unsigned char) *end)) end++;
    if (*end != '\0') return 0;

    *frequency = parsed;
    return 1;
}

/*
 * Allow the scheduler to choose between all detected highest-frequency cores.
 * Pinning to a single "big" core can unnecessarily serialize launcher work.
 * If the device does not expose per-core cpufreq data, leave affinity unchanged.
 */
void bigcore_set_affinity(void) {
    unsigned long max_frequency = 0;
    cpu_set_t allowed_affinity_set;
    cpu_set_t bigcore_affinity_set;
    CPU_ZERO(&allowed_affinity_set);
    CPU_ZERO(&bigcore_affinity_set);

    /*
     * Android may restrict an app to a cpuset that excludes some physical
     * big cores. Intersect with the current allowed mask before requesting
     * affinity, otherwise sched_setaffinity can fail with EINVAL.
     */
    if (sched_getaffinity(0, sizeof(allowed_affinity_set), &allowed_affinity_set) != 0) {
        fprintf(stderr, "bigcore: cannot read allowed CPU mask: %s; keeping scheduler affinity\\n", strerror(errno));
        return;
    }

    unsigned int detected_cores = 0;
    unsigned int selected_cores = 0;
    long configured_cores = sysconf(_SC_NPROCESSORS_CONF);
    if (configured_cores <= 0) configured_cores = CPU_SETSIZE;
    if (configured_cores > CPU_SETSIZE) configured_cores = CPU_SETSIZE;

    for (unsigned int cpu = 0; cpu < (unsigned int) configured_cores; cpu++) {
        unsigned long frequency = 0;
        if (!bigcore_read_max_frequency(cpu, &frequency)) {
            /* CPU IDs can be sparse/offline; continue checking configured IDs. */
            continue;
        }

        detected_cores++;
        if (frequency > max_frequency) {
            max_frequency = frequency;
            CPU_ZERO(&bigcore_affinity_set);
            CPU_ZERO(&bigcore_affinity_set);
            if (CPU_ISSET(cpu, &allowed_affinity_set)) {
                CPU_SET(cpu, &bigcore_affinity_set);
                selected_cores = 1;
            } else {
                selected_cores = 0;
            }
        } else if (frequency == max_frequency) {
            if (CPU_ISSET(cpu, &allowed_affinity_set)) {
                CPU_SET(cpu, &bigcore_affinity_set);
                selected_cores++;
            }
        }
    }

    if (detected_cores == 0 || selected_cores == 0) {
        fprintf(stderr, "bigcore: per-core frequency data unavailable; keeping scheduler affinity\n");
        return;
    }

    if (sched_setaffinity(0, sizeof(bigcore_affinity_set), &bigcore_affinity_set) != 0) {
        fprintf(stderr, "bigcore: setting affinity failed: %s\n", strerror(errno));
        return;
    }

    fprintf(
        stderr,
        "bigcore: affinity allows %u highest-frequency core(s) (max %lu kHz)\n",
        selected_cores,
        max_frequency
    );
}
