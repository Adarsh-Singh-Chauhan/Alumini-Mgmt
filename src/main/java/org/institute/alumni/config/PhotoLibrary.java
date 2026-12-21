package org.institute.alumni.config;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * The photographs the site may use. To swap in a client's own photos, replace the
 * files in static/img (name.jpg and name-sm.jpg) and update the entries here.
 */
@Component("photos")
public class PhotoLibrary {

    public record Photo(String key, String label, String alt, int width, int height, int smallWidth) {
        public String getKey() { return key; }
        public String getLabel() { return label; }
        public String getAlt() { return alt; }
        public int getWidth() { return width; }
        public int getHeight() { return height; }
        public String getSrc() { return "/img/" + key + ".jpg"; }
        public String getSmall() { return "/img/" + key + "-sm.jpg"; }
        public String getSrcset() { return getSmall() + " " + smallWidth + "w, " + getSrc() + " " + width + "w"; }
    }

    private final Map<String, Photo> photos = new LinkedHashMap<>();

    public PhotoLibrary() {
        add(new Photo("kahn_plaza", "The plaza", "Exposed brick buildings with large circular openings around a wide lawn", 2400, 1350, 1200));
        add(new Photo("kahn_lawn", "The lawn", "Brick dormitory blocks on either side of a lawn under a monsoon sky", 1920, 1277, 960));
        add(new Photo("conv2", "Convocation day", "Graduates in white walking across a green campus on convocation day", 1280, 958, 800));
        add(new Photo("caps", "Caps in the air", "Graduates throwing their caps in the air at convocation", 1280, 656, 800));
        add(new Photo("kahn_night", "The plaza at night", "A brick courtyard lit by lamps at night, with a few people standing on the lawn", 1920, 1079, 960));
        add(new Photo("library", "The reading room", "A library reading room with long wooden tables under strip lights", 1920, 1440, 960));
        add(new Photo("dorms", "The dormitories", "Brick dormitory blocks among trees, with a lawn in front", 1920, 1277, 960));
        add(new Photo("corridor", "The corridor", "A long brick corridor at night, lit by a row of wall lamps", 1920, 1277, 960));
        add(new Photo("arch", "The arch", "A low brick arch lit from inside at night", 1920, 1277, 960));
        add(new Photo("faculty_block", "The faculty block", "A long brick block with deep-set windows under a monsoon sky", 1920, 1277, 960));
        add(new Photo("iim_indore", "Indore: the hilltop campus", "A red stone campus on a hilltop seen from above under a dramatic evening sky", 1920, 774, 960));
        add(new Photo("iisc", "Bengaluru: the main building", "A grey stone building with a central tower behind bare branches", 1920, 1277, 960));
        add(new Photo("mumbai_university", "Mumbai: the university", "A stone university building with a clock tower rising behind it", 1920, 1440, 960));
        add(new Photo("bhu", "Varanasi: the campus from the air", "A wide green university campus seen from the air, with the city around it", 1920, 751, 960));
        add(new Photo("rajabai", "Mumbai: the clock tower at night", "A lit clock tower and court building across a dark maidan at night", 1920, 1384, 960));
        add(new Photo("iim_bangalore", "Bengaluru: the amphitheatre", "A grassed amphitheatre ringed by trees on a campus", 1920, 1080, 960));
        add(new Photo("hawa_mahal", "Jaipur: Hawa Mahal", "The pink sandstone front of Hawa Mahal with its rows of small windows", 1920, 1440, 960));
        add(new Photo("howrah", "Kolkata: Howrah Bridge", "Howrah Bridge across the Hooghly on a foggy morning, with birds over the water", 1920, 1248, 960));
        add(new Photo("golden_temple", "Amritsar: the Golden Temple", "The Golden Temple seen across its pool of water", 1920, 1280, 960));
        add(new Photo("backwaters", "Kerala: the backwaters", "Houseboats on a wide backwater lined with coconut palms", 1920, 1280, 960));
        add(new Photo("rajwada", "Indore: Rajwada", "The seven-storey front of Rajwada palace above a busy square", 1920, 1322, 960));
        add(new Photo("india_gate", "New Delhi: India Gate", "India Gate seen from below against a sky of small clouds", 1920, 1280, 960));
        add(new Photo("mysore", "Mysuru: the palace at dusk", "Mysore Palace lit in gold against a deep blue evening sky", 1920, 1158, 960));
    }

    private void add(Photo photo) {
        photos.put(photo.key(), photo);
    }

    public Photo get(String key) {
        return photos.getOrDefault(key == null ? "" : key, photos.get("kahn_lawn"));
    }

    public Collection<Photo> getAll() {
        return photos.values();
    }

    private static final java.util.Map<String, String> CITY = java.util.Map.ofEntries(
            java.util.Map.entry("Mumbai", "rajabai"), java.util.Map.entry("Bengaluru", "iisc"),
            java.util.Map.entry("New Delhi", "india_gate"), java.util.Map.entry("Gurugram", "india_gate"),
            java.util.Map.entry("Noida", "india_gate"), java.util.Map.entry("Jaipur", "hawa_mahal"),
            java.util.Map.entry("Kolkata", "howrah"), java.util.Map.entry("Kochi", "backwaters"),
            java.util.Map.entry("Indore", "rajwada"), java.util.Map.entry("Ahmedabad", "kahn_plaza"));

    /** The key of a photograph taken in that city, or a general one when there is none. */
    public String forCity(String city) {
        return CITY.getOrDefault(city == null ? "" : city, "conv2");
    }

    private static final java.util.Map<String, String> CREDIT = java.util.Map.ofEntries(
            java.util.Map.entry("kahn_plaza", "Perspectives, the Photography Club of IIM Ahmedabad, CC BY-SA 4.0"),
            java.util.Map.entry("kahn_lawn", "Students of IIMA, CC BY 3.0"),
            java.util.Map.entry("conv2", "Akashdoley13, CC BY-SA 4.0"),
            java.util.Map.entry("caps", "AKS.9955, CC BY-SA 4.0"),
            java.util.Map.entry("kahn_night", "Students of IIMA, CC BY 3.0"),
            java.util.Map.entry("library", "Students of IIMA, CC BY 3.0"),
            java.util.Map.entry("dorms", "Students of IIMA, CC BY 3.0"),
            java.util.Map.entry("corridor", "Students of IIMA, CC BY 3.0"),
            java.util.Map.entry("arch", "Students of IIMA, CC BY 3.0"),
            java.util.Map.entry("faculty_block", "Students of IIMA, CC BY 3.0"),
            java.util.Map.entry("iim_indore", "trakesht, CC BY-SA 3.0"),
            java.util.Map.entry("iisc", "Sreenivas7286, CC BY-SA 4.0"),
            java.util.Map.entry("mumbai_university", "Gnoeee, CC BY-SA 4.0"),
            java.util.Map.entry("bhu", "Rosehubwiki, CC BY 4.0"),
            java.util.Map.entry("rajabai", "Ronakshah1990, CC BY-SA 4.0"),
            java.util.Map.entry("iim_bangalore", "Apb2693, CC BY-SA 4.0"),
            java.util.Map.entry("hawa_mahal", "Chainwit., CC BY-SA 4.0"),
            java.util.Map.entry("howrah", "Dey.sandip, CC BY-SA 3.0"),
            java.util.Map.entry("golden_temple", "Oleg Yunakov, CC BY-SA 3.0"),
            java.util.Map.entry("backwaters", "Vyacheslav Argenberg, CC BY 4.0"),
            java.util.Map.entry("rajwada", "Bernard Gagnon, CC BY-SA 3.0"),
            java.util.Map.entry("india_gate", "Mike_fleming, CC BY-SA 2.0"),
            java.util.Map.entry("mysore", "Shivamallika, CC BY-SA 4.0"));

    /** Who took the photograph and the licence it is shared under, as listed on Wikimedia Commons. */
    public String credit(String key) {
        return CREDIT.getOrDefault(key, "");
    }
}
