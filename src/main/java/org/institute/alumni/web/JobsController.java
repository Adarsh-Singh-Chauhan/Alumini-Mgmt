package org.institute.alumni.web;

import java.util.List;
import java.util.Locale;
import org.institute.alumni.domain.Job;
import org.institute.alumni.domain.MentorProfile;
import org.institute.alumni.repository.JobRepository;
import org.institute.alumni.repository.MentorProfileRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class JobsController {

    private final JobRepository jobs;
    private final MentorProfileRepository mentors;

    public JobsController(JobRepository jobs, MentorProfileRepository mentors) {
        this.jobs = jobs;
        this.mentors = mentors;
    }

    private static boolean has(String s) {
        return s != null && !s.isBlank();
    }

    private static boolean contains(String haystack, String needle) {
        return haystack != null && haystack.toLowerCase(Locale.ENGLISH).contains(needle.trim().toLowerCase(Locale.ENGLISH));
    }

    @GetMapping("/jobs")
    public String jobs(@RequestParam(name = "area", required = false) String area,
            @RequestParam(name = "country", required = false) String country,
            @RequestParam(name = "q", required = false) String q, Model model) {
        List<Job> all = jobs.findAllByOrderByPostedOnDescIdDesc();
        List<Job> shown = all.stream()
                .filter(j -> !has(area) || area.equals(j.getArea()))
                .filter(j -> !has(country) || country.equals(j.getCountry()))
                .filter(j -> !has(q) || contains(j.getTitle(), q) || contains(j.getCompany(), q) || contains(j.getCity(), q))
                .toList();
        model.addAttribute("jobs", shown);
        model.addAttribute("areas", all.stream().map(job -> job.getArea()).distinct().sorted().toList());
        model.addAttribute("countries", all.stream().map(job -> job.getCountry()).distinct().sorted().toList());
        model.addAttribute("area", area);
        model.addAttribute("country", country);
        model.addAttribute("q", q);
        return "jobs";
    }

    @GetMapping("/mentors")
    public String mentors(@RequestParam(name = "area", required = false) String area,
            @RequestParam(name = "country", required = false) String country, Model model) {
        List<MentorProfile> all = mentors.findAllByOrderByAreaAscIdAsc();
        List<MentorProfile> shown = all.stream()
                .filter(m -> !has(area) || area.equals(m.getArea()))
                .filter(m -> !has(country) || country.equals(m.getAlumnus().getCountry()))
                .toList();
        model.addAttribute("mentors", shown);
        model.addAttribute("areas", all.stream().map(mentor -> mentor.getArea()).distinct().sorted().toList());
        model.addAttribute("countries", all.stream().map(m -> m.getAlumnus().getCountry()).distinct().sorted().toList());
        model.addAttribute("area", area);
        model.addAttribute("country", country);
        return "mentors";
    }
}
