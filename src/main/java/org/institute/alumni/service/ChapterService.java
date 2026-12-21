package org.institute.alumni.service;

import java.time.LocalDateTime;
import java.util.List;
import org.institute.alumni.domain.Chapter;
import org.institute.alumni.domain.ChapterMeet;
import org.institute.alumni.repository.ChapterMeetRepository;
import org.institute.alumni.repository.ChapterRepository;
import org.springframework.stereotype.Service;

@Service
public class ChapterService {

    /** A chapter with the meet to show beside it. */
    public record Row(Chapter chapter, ChapterMeet meet) {
        public Chapter getChapter() { return chapter; }
        public ChapterMeet getMeet() { return meet; }
    }

    private final ChapterRepository chapters;
    private final ChapterMeetRepository meets;

    public ChapterService(ChapterRepository chapters, ChapterMeetRepository meets) {
        this.chapters = chapters;
        this.meets = meets;
    }

    /** The next meet, or the most recent one when nothing is scheduled yet. */
    public ChapterMeet nextMeet(Chapter chapter) {
        return meets.findFirstByChapterAndStartsAtGreaterThanEqualOrderByStartsAtAsc(chapter, LocalDateTime.now().minusHours(12))
                .or(() -> meets.findFirstByChapterOrderByStartsAtDesc(chapter))
                .orElse(null);
    }

    /** Chapters in India or abroad, largest first. A limit of 0 means all of them. */
    public List<Row> rows(boolean abroad, int limit) {
        List<Chapter> list = chapters.findByAbroadOrderByMembersDesc(abroad);
        if (limit > 0 && list.size() > limit) {
            list = list.subList(0, limit);
        }
        return list.stream().map(c -> new Row(c, nextMeet(c))).toList();
    }
}
