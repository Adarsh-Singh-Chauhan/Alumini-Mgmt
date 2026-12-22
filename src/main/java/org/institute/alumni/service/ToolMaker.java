package org.institute.alumni.service;

import jakarta.annotation.PostConstruct;
import java.util.List;
import org.institute.alumni.config.ToolShelf;
import org.institute.alumni.domain.CustomTool;
import org.institute.alumni.domain.Institution;
import org.institute.alumni.repository.CustomToolRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tools the platform team makes from the console. Each is stored, then placed on the shelf beside the built-in
 * tools, where the same pages serve it: the list, the form, replies or votes, and the office's reading queue.
 */
@Service
public class ToolMaker {

    public static final List<String> KINDS = List.of("BOARD", "THREAD", "POLL");

    private final CustomToolRepository tools;
    private final ToolShelf shelf;
    private final OfficeLog log;

    public ToolMaker(CustomToolRepository tools, ToolShelf shelf, OfficeLog log) {
        this.tools = tools;
        this.shelf = shelf;
        this.log = log;
    }

    /** Puts the stored tools that are switched on onto the shelf. Run at start and after every change. */
    @PostConstruct
    public void reload() {
        shelf.setMade(tools.findAllByOrderByIdAsc().stream().filter(CustomTool::isActive).map(ToolMaker::place).toList());
    }

    private static String or(String text, String fallback) {
        return text == null || text.isBlank() ? fallback : text.trim();
    }

    private static String blank(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    private static ToolShelf.Tool place(CustomTool c) {
        ToolShelf.Kind kind = "THREAD".equals(c.getKind()) ? ToolShelf.Kind.THREAD
                : ("POLL".equals(c.getKind()) ? ToolShelf.Kind.POLL : ToolShelf.Kind.BOARD);
        ToolShelf.Tool tool = ToolShelf.made(c.getGroupName(), c.getKey(), c.getName(), kind,
                ToolShelf.TINTS.contains(c.getTint()) ? c.getTint() : "indigo", or(c.getIcon(), "list"), or(c.getBlurb(), ""));
        // A poll is always put by the office: members vote, they do not add questions.
        if (c.getWho() == CustomTool.Who.OFFICE || kind == ToolShelf.Kind.POLL) {
            tool.office();
        } else if (c.getWho() == CustomTool.Who.MODERATED) {
            tool.moderated();
        }
        if (c.isMembersOnly()) {
            tool.membersOnly();
        }
        tool.fields(or(c.getTitleLabel(), kind == ToolShelf.Kind.POLL ? "Question" : "Title"), or(c.getBodyLabel(), "Details"),
                blank(c.getTagLabel()), blank(c.getPlaceLabel()), blank(c.getLinkLabel()));
        tool.noun(or(c.getNoun(), kind == ToolShelf.Kind.POLL ? "poll" : (kind == ToolShelf.Kind.THREAD ? "topic" : "entry")));
        tool.onlyFor = c.getOnlyFor() == null ? null : c.getOnlyFor().getId();
        return tool;
    }

    public List<CustomTool> all() {
        return tools.findAllByOrderByIdAsc();
    }

    /** What is wrong with a new tool as typed, or null when it can be made. */
    public String problem(String name, String key) {
        if (name == null || name.isBlank()) {
            return "Give the tool a name.";
        }
        if (key == null || !key.matches("[a-z0-9]+(-[a-z0-9]+)*") || key.length() > 40) {
            return "The name needs at least one letter or number.";
        }
        if (shelf.isBuiltIn(key) || tools.existsByKey(key)) {
            return "There is already a tool at /tools/" + key + ". Choose another name.";
        }
        if (List.of("albums", "batches", "card", "invite", "payments").contains(key)) {
            return "That name is taken by a page of the site. Choose another name.";
        }
        return null;
    }

    private void fill(CustomTool tool, String name, String groupName, String kind, String blurb, String tint, String icon,
            CustomTool.Who who, boolean membersOnly, String titleLabel, String bodyLabel, String tagLabel, String placeLabel,
            String linkLabel, String noun, Institution onlyFor) {
        tool.setName(clip(name, 40));
        tool.setGroupName(or(clip(groupName, 40), "More"));
        if ("Admin".equalsIgnoreCase(tool.getGroupName())) {
            tool.setGroupName("More");
        }
        tool.setKind(KINDS.contains(kind) ? kind : "BOARD");
        tool.setBlurb(clip(blurb, 160));
        tool.setTint(ToolShelf.TINTS.contains(tint) ? tint : "indigo");
        tool.setIcon(shelf.getIconNames().contains(icon) ? icon : "list");
        tool.setWho(who == null ? CustomTool.Who.MODERATED : who);
        tool.setMembersOnly(membersOnly);
        tool.setTitleLabel(clip(titleLabel, 40));
        tool.setBodyLabel(clip(bodyLabel, 40));
        tool.setTagLabel(clip(tagLabel, 60));
        tool.setPlaceLabel(clip(placeLabel, 40));
        tool.setLinkLabel(clip(linkLabel, 40));
        tool.setNoun(clip(noun, 30));
        tool.setOnlyFor(onlyFor);
    }

    private static String clip(String text, int most) {
        String t = blank(text);
        return t != null && t.length() > most ? t.substring(0, most) : t;
    }

    @Transactional
    public CustomTool make(String name, String groupName, String kind, String blurb, String tint, String icon,
            CustomTool.Who who, boolean membersOnly, String titleLabel, String bodyLabel, String tagLabel, String placeLabel,
            String linkLabel, String noun, Institution onlyFor) {
        CustomTool tool = new CustomTool();
        tool.setKey(Slugs.of(name));
        fill(tool, name, groupName, kind, blurb, tint, icon, who, membersOnly, titleLabel, bodyLabel, tagLabel, placeLabel, linkLabel, noun, onlyFor);
        tools.saveAndFlush(tool);
        reload();
        log.record("Made a tool", tool.getName() + " at /tools/" + tool.getKey()
                + (onlyFor == null ? ", for every institution" : ", for " + onlyFor.getShortName()));
        return tool;
    }

    /** Changes everything but the address: the posts already in the tool stay where they are. */
    @Transactional
    public CustomTool change(Long id, String name, String groupName, String blurb, String tint, String icon,
            CustomTool.Who who, boolean membersOnly, String titleLabel, String bodyLabel, String tagLabel, String placeLabel,
            String linkLabel, String noun, Institution onlyFor) {
        CustomTool tool = tools.findById(id).orElseThrow();
        fill(tool, name, groupName, tool.getKind(), blurb, tint, icon, who, membersOnly, titleLabel, bodyLabel, tagLabel, placeLabel, linkLabel, noun, onlyFor);
        tools.saveAndFlush(tool);
        reload();
        log.record("Changed a tool", tool.getName());
        return tool;
    }

    /** Takes a tool off the shelf, or puts it back. Its posts are kept either way. */
    @Transactional
    public CustomTool toggle(Long id) {
        CustomTool tool = tools.findById(id).orElseThrow();
        tool.setActive(!tool.isActive());
        tools.saveAndFlush(tool);
        reload();
        log.record(tool.isActive() ? "Put a tool back on the shelf" : "Took a tool off the shelf", tool.getName());
        return tool;
    }
}
