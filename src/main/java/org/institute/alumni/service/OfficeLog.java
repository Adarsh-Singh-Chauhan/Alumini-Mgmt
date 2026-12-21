package org.institute.alumni.service;

import java.util.List;
import org.institute.alumni.config.AccountPrincipal;
import org.institute.alumni.domain.OfficeLogEntry;
import org.institute.alumni.repository.OfficeLogRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/** The activity log. Every decision the office takes in the admin desk is written here. */
@Service
public class OfficeLog {

    private final OfficeLogRepository entries;

    public OfficeLog(OfficeLogRepository entries) {
        this.entries = entries;
    }

    public void record(String action, String detail) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String actor = auth != null && auth.getPrincipal() instanceof AccountPrincipal p ? p.getUsername() : "system";
        String d = detail == null ? "" : detail;
        entries.save(new OfficeLogEntry(actor, action, d.length() > 400 ? d.substring(0, 400) : d));
    }

    public List<OfficeLogEntry> latest() {
        return entries.findTop100ByOrderByIdDesc();
    }
}
