package org.institute.alumni.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * The sections the platform team can switch on or off for one institution: every tool on the shelf, and the
 * two sections that are not tools. The admin desk is not here (privileges decide that), and neither are the
 * pages that explain the site.
 */
@Component("features")
public class Features {

    public record Feature(String key, String name, String path, String group) {
        public String getKey() { return key; }
        public String getName() { return name; }
        public String getPath() { return path; }
        public String getGroup() { return group; }
    }

    private static final List<Feature> SECTIONS = List.of(
            new Feature("batch-news", "Batch news", "/class-notes", "Sections"),
            new Feature("magazine", "Magazine", "/magazine", "Sections"));

    /** Never switched off: the pages that say what the site is and how to use it. */
    private static final Set<String> ALWAYS = Set.of("page", "features", "user-guide");

    private final ToolShelf shelf;

    public Features(ToolShelf shelf) {
        this.shelf = shelf;
    }

    public List<Feature> all() {
        List<Feature> all = new ArrayList<>(SECTIONS);
        for (ToolShelf.Group group : shelf.getGroups()) {
            if (group.name.equals("Admin")) {
                continue;
            }
            for (ToolShelf.Tool tool : group.tools) {
                if (!ALWAYS.contains(tool.key)) {
                    all.add(new Feature(tool.key, tool.name, tool.getPath(), group.name));
                }
            }
        }
        return all;
    }

    /** The features under the group they are shown in. */
    public Map<String, List<Feature>> getGrouped() {
        Map<String, List<Feature>> grouped = new LinkedHashMap<>();
        for (Feature feature : all()) {
            grouped.computeIfAbsent(feature.group(), k -> new ArrayList<>()).add(feature);
        }
        return grouped;
    }

    public boolean known(String key) {
        return all().stream().anyMatch(feature -> feature.key().equals(key));
    }

    /** The feature a path belongs to: the path itself or anything under it. The longest match wins. */
    public Optional<Feature> at(String path) {
        Feature best = null;
        for (Feature feature : all()) {
            String at = feature.path();
            if ((path.equals(at) || path.startsWith(at + "/")) && (best == null || at.length() > best.path().length())) {
                best = feature;
            }
        }
        return Optional.ofNullable(best);
    }
}
