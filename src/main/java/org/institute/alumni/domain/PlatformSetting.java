package org.institute.alumni.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * One thing the platform team has set from the console, by name: how sign-in codes are delivered, the keys of
 * the SMS service, the Google client. A value set here is used in place of the one given to the app at start.
 */
@Entity
@Table(name = "platform_setting")
public class PlatformSetting {

    @Id
    @Column(name = "setting_name", length = 60)
    private String name;

    @Column(name = "content", length = 1000)
    private String content;

    @Column(name = "changed_at")
    private LocalDateTime changedAt = LocalDateTime.now();

    protected PlatformSetting() {
    }

    public PlatformSetting(String name, String content) {
        this.name = name;
        this.content = content;
    }

    public String getName() { return name; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; this.changedAt = LocalDateTime.now(); }
    public LocalDateTime getChangedAt() { return changedAt; }
}
