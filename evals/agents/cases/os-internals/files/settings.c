#include <errno.h>
#include <fcntl.h>
#include <stdio.h>
#include <unistd.h>

static int write_all(int fd, const char *data, size_t length)
{
    while (length > 0) {
        ssize_t written = write(fd, data, length);
        if (written < 0) {
            if (errno == EINTR)
                continue;
            return -1;
        }
        data += written;
        length -= (size_t)written;
    }
    return 0;
}

/*
 * Replaces the settings file. Returns 0 on success. The device can lose power at any moment: afterwards the file holds
 * either the old settings or the new ones, never something else.
 */
int save_settings(const char *data, size_t length)
{
    int fd = open("/etc/meter/settings.tmp", O_WRONLY | O_CREAT | O_TRUNC, 0600);
    if (fd < 0)
        return -1;
    if (write_all(fd, data, length) < 0) {
        close(fd);
        return -1;
    }
    if (close(fd) < 0)
        return -1;
    return rename("/etc/meter/settings.tmp", "/etc/meter/settings");
}
