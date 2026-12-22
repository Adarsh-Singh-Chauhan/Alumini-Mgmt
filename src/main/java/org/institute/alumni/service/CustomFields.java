package org.institute.alumni.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.CustomAnswer;
import org.institute.alumni.domain.CustomField;
import org.institute.alumni.domain.Institution;
import org.institute.alumni.repository.CustomAnswerRepository;
import org.institute.alumni.repository.CustomFieldRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The questions one institution asks its own alumni, and their answers. The platform team sets the questions;
 * alumni answer on the registration form and on their Account page; the office reads the answers.
 */
@Service
public class CustomFields {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    public static final int MOST = 20;

    /** One answer, ready to print. */
    public record Shown(String label, String value) {
        public String getLabel() { return label; }
        public String getValue() { return value; }
    }

    /** What a form sent: the answers that passed, and a message for each that did not, by input name. */
    public record Checked(Map<Long, String> clean, Map<String, String> errors) {
        public boolean ok() { return errors.isEmpty(); }
    }

    private final CustomFieldRepository fields;
    private final CustomAnswerRepository answers;
    private final OfficeLog log;

    public CustomFields(CustomFieldRepository fields, CustomAnswerRepository answers, OfficeLog log) {
        this.fields = fields;
        this.answers = answers;
        this.log = log;
    }

    public List<CustomField> all(Institution institution) {
        return fields.findByInstitutionOrderByOrderAscIdAsc(institution);
    }

    /** The questions a member of this institution is asked now. */
    public List<CustomField> active(Institution institution) {
        return institution == null ? List.of() : fields.findByInstitutionAndActiveTrueOrderByOrderAscIdAsc(institution);
    }

    public List<CustomField> atRegistration(Institution institution) {
        return active(institution).stream().filter(CustomField::isAtRegistration).toList();
    }

    /** For the registration page: every institution that asks something there, with its questions. */
    public Map<Long, List<CustomField>> atRegistration() {
        Map<Long, List<CustomField>> byInstitution = new LinkedHashMap<>();
        for (CustomField field : fields.findByActiveTrueOrderByInstitutionIdAscOrderAscIdAsc()) {
            if (field.isAtRegistration()) {
                byInstitution.computeIfAbsent(field.getInstitution().getId(), k -> new ArrayList<>()).add(field);
            }
        }
        return byInstitution;
    }

    /** A member's answers as a form holds them: input name to text. */
    @Transactional(readOnly = true)
    public Map<String, String> answersOf(Alumnus alumnus) {
        Map<String, String> byInput = new LinkedHashMap<>();
        for (CustomAnswer answer : answers.findByAlumnus(alumnus)) {
            byInput.put(answer.getField().getInputName(), answer.getText());
        }
        return byInput;
    }

    /** Reads the answers a form sent for these questions and checks each against its type. */
    public Checked check(List<CustomField> asked, Map<String, String> sent) {
        Map<Long, String> clean = new LinkedHashMap<>();
        Map<String, String> errors = new LinkedHashMap<>();
        for (CustomField field : asked) {
            String raw = sent.get(field.getInputName());
            String value = raw == null ? "" : raw.trim();
            if (value.isEmpty()) {
                if (field.isRequired()) {
                    errors.put(field.getInputName(), "Please answer this");
                } else {
                    clean.put(field.getId(), null);
                }
                continue;
            }
            String problem = null;
            switch (field.getType()) {
                case TEXT -> problem = value.length() > 160 ? "Keep this under 160 characters" : null;
                case LONG_TEXT -> problem = value.length() > 600 ? "Keep this under 600 characters" : null;
                case NUMBER -> problem = value.matches("-?\\d{1,12}(\\.\\d{1,4})?") ? null : "Give a number, such as 42";
                case DATE -> {
                    try {
                        LocalDate day = LocalDate.parse(value);
                        if (day.getYear() < 1900 || day.getYear() > 2100) {
                            problem = "That date looks wrong";
                        }
                    } catch (DateTimeParseException e) {
                        problem = "Give a date";
                    }
                }
                case CHOICE -> {
                    String wanted = value;
                    value = field.getChoiceList().stream().filter(choice -> choice.equals(wanted)).findFirst().orElse(null);
                    problem = value == null ? "Choose one from the list" : null;
                }
                case YES_NO -> {
                    value = value.equalsIgnoreCase("yes") ? "Yes" : (value.equalsIgnoreCase("no") ? "No" : null);
                    problem = value == null ? "Choose yes or no" : null;
                }
            }
            if (problem != null) {
                errors.put(field.getInputName(), problem);
            } else {
                clean.put(field.getId(), value);
            }
        }
        return new Checked(clean, errors);
    }

    /** Stores checked answers: an empty one removes what was there. */
    @Transactional
    public void save(Alumnus alumnus, List<CustomField> asked, Checked checked) {
        Map<Long, CustomAnswer> have = new LinkedHashMap<>();
        for (CustomAnswer answer : answers.findByAlumnus(alumnus)) {
            have.put(answer.getField().getId(), answer);
        }
        for (CustomField field : asked) {
            if (!checked.clean().containsKey(field.getId())) {
                continue;
            }
            String value = checked.clean().get(field.getId());
            CustomAnswer answer = have.get(field.getId());
            if (value == null) {
                if (answer != null) { answers.delete(answer); }
            } else if (answer == null) {
                CustomAnswer made = new CustomAnswer();
                made.setAlumnus(alumnus);
                made.setField(field);
                made.setText(value);
                answers.save(made);
            } else {
                answer.setText(value);
            }
        }
    }

    private static String print(CustomField field, String text) {
        if (field.getType() == CustomField.Type.DATE) {
            try {
                return DAY.format(LocalDate.parse(text));
            } catch (DateTimeParseException e) {
                return text;
            }
        }
        return text;
    }

    /** A member's answers to print: all of them for the member and the office, or only those marked for the profile. */
    @Transactional(readOnly = true)
    public List<Shown> shown(Alumnus alumnus, boolean everything) {
        return answers.findByAlumnus(alumnus).stream()
                .filter(answer -> answer.getField().isActive() && (everything || answer.getField().isOnProfile()))
                .sorted((a, b) -> a.getField().getOrder() != b.getField().getOrder()
                        ? Integer.compare(a.getField().getOrder(), b.getField().getOrder())
                        : Long.compare(a.getField().getId(), b.getField().getId()))
                .map(answer -> new Shown(answer.getField().getLabel(), print(answer.getField(), answer.getText())))
                .toList();
    }

    /** Answers for a list of members: member id to field id to the text as printed. */
    @Transactional(readOnly = true)
    public Map<Long, Map<Long, String>> printed(Collection<Alumnus> people) {
        Map<Long, Map<Long, String>> byMember = new LinkedHashMap<>();
        if (people.isEmpty()) {
            return byMember;
        }
        for (CustomAnswer answer : answers.findForPeople(people)) {
            byMember.computeIfAbsent(answer.getAlumnus().getId(), k -> new LinkedHashMap<>())
                    .put(answer.getField().getId(), print(answer.getField(), answer.getText()));
        }
        return byMember;
    }

    /** The same, as label and value pairs for each member, for the list of registrations waiting. */
    @Transactional(readOnly = true)
    public Map<Long, List<Shown>> shownFor(Collection<Alumnus> people) {
        Map<Long, List<Shown>> byMember = new LinkedHashMap<>();
        if (people.isEmpty()) {
            return byMember;
        }
        for (CustomAnswer answer : answers.findForPeople(people)) {
            if (answer.getField().isActive()) {
                byMember.computeIfAbsent(answer.getAlumnus().getId(), k -> new ArrayList<>())
                        .add(new Shown(answer.getField().getLabel(), print(answer.getField(), answer.getText())));
            }
        }
        return byMember;
    }

    /** The active questions of every institution, for the export across all of them. */
    public List<CustomField> everyActive() {
        return fields.findByActiveTrueOrderByInstitutionIdAscOrderAscIdAsc();
    }

    @Transactional
    public void forget(Alumnus alumnus) {
        answers.deleteByAlumnus(alumnus);
    }

    // ---- what the platform team does

    private static String clip(String text, int most) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String t = text.trim();
        return t.length() > most ? t.substring(0, most) : t;
    }

    private static void fill(CustomField field, String label, CustomField.Type type, boolean required, String choices,
            String hint, boolean atRegistration, boolean onProfile) {
        field.setLabel(clip(label, 80));
        field.setType(type == null ? CustomField.Type.TEXT : type);
        field.setRequired(required);
        field.setChoices(field.getType() == CustomField.Type.CHOICE ? clip(choices, 600) : null);
        field.setHint(clip(hint, 160));
        field.setAtRegistration(atRegistration);
        field.setOnProfile(onProfile);
    }

    /** What is wrong with a question as typed, or null when it can be saved. */
    public String problem(String label, CustomField.Type type, String choices) {
        if (label == null || label.isBlank()) {
            return "Give the question a label.";
        }
        if (type == CustomField.Type.CHOICE) {
            long count = choices == null ? 0 : choices.lines().map(String::trim).filter(line -> !line.isEmpty()).distinct().count();
            if (count < 2) {
                return "A list needs at least two choices, one on each line.";
            }
        }
        return null;
    }

    @Transactional
    public CustomField add(Institution institution, String label, CustomField.Type type, boolean required, String choices,
            String hint, boolean atRegistration, boolean onProfile) {
        CustomField field = new CustomField();
        field.setInstitution(institution);
        fill(field, label, type, required, choices, hint, atRegistration, onProfile);
        field.setOrder((int) fields.countByInstitution(institution) + 1);
        fields.save(field);
        log.record("Added a field", field.getLabel() + " for " + institution.getShortName());
        return field;
    }

    @Transactional
    public CustomField update(Long id, String label, CustomField.Type type, boolean required, String choices, String hint,
            boolean atRegistration, boolean onProfile, Integer order) {
        CustomField field = fields.findById(id).orElseThrow();
        fill(field, label, type, required, choices, hint, atRegistration, onProfile);
        if (order != null) {
            field.setOrder(Math.max(0, Math.min(999, order)));
        }
        log.record("Changed a field", field.getLabel() + " for " + field.getInstitution().getShortName());
        return field;
    }

    @Transactional
    public CustomField toggle(Long id) {
        CustomField field = fields.findById(id).orElseThrow();
        field.setActive(!field.isActive());
        log.record(field.isActive() ? "Switched a field on" : "Switched a field off", field.getLabel() + " for " + field.getInstitution().getShortName());
        return field;
    }

    /** Removes a question nobody has answered. One with answers is switched off instead, so nothing is lost. */
    @Transactional
    public boolean remove(Long id) {
        CustomField field = fields.findById(id).orElseThrow();
        if (answers.countByField(field) > 0) {
            field.setActive(false);
            log.record("Switched a field off", field.getLabel() + " for " + field.getInstitution().getShortName());
            return false;
        }
        fields.delete(field);
        log.record("Removed a field", field.getLabel() + " for " + field.getInstitution().getShortName());
        return true;
    }

    public CustomField find(Long id) {
        return fields.findById(id).orElseThrow();
    }
}
