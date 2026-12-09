import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Random;

/**
 * Generates deterministic development-only catalog data for the BookNest instrumentation seeder.
 *
 * <p>The generated mock records are metadata-only. The small curated list contains public-domain
 * EPUB sources that must still be reviewed for the jurisdiction where the demonstration occurs.
 */
public final class GenerateDemoCatalog {
    private static final long DEFAULT_SEED = 2027L;
    private static final int DEFAULT_MOCK_COUNT = 60;
    private static final int MAX_MOCK_COUNT = 500;

    private static final String[] TITLE_PREFIXES = {
            "The Hidden", "The Last", "The Quiet", "The Golden", "A Study of",
            "Letters from", "Chronicles of", "Beyond the", "The Secret", "Winter in"
    };
    private static final String[] TITLE_SUBJECTS = {
            "Library", "Garden", "Harbor", "Moon", "Archive", "Clockmaker",
            "Paper City", "Northern Road", "Glass House", "Map Room"
    };
    private static final String[] FIRST_NAMES = {
            "Avery", "Morgan", "Riley", "Quinn", "Taylor", "Jordan",
            "Casey", "Rowan", "Emery", "Skyler"
    };
    private static final String[] LAST_NAMES = {
            "Nguyen", "Tran", "Le", "Pham", "Hoang", "Bennett",
            "Miller", "Hart", "Reed", "Sutton"
    };
    private static final String[] CATEGORIES = {
            "Fiction", "Mystery", "Adventure", "Science fiction", "History", "Poetry"
    };

    private GenerateDemoCatalog() {
    }

    public static void main(String[] args) throws IOException {
        Arguments arguments = Arguments.parse(args);
        String json = generate(arguments.mockCount, arguments.seed);
        if ("-".equals(arguments.output)) {
            System.out.print(json);
            return;
        }
        Path output = Path.of(arguments.output);
        Files.createDirectories(output.getParent());
        Files.writeString(output, json, StandardCharsets.UTF_8);
        System.out.println("Generated " + (arguments.mockCount + curatedBookCount())
                + " demo records at " + output.toAbsolutePath());
    }

    static String generate(int mockCount, long seed) {
        if (mockCount < 0 || mockCount > MAX_MOCK_COUNT) {
            throw new IllegalArgumentException("mockCount must be between 0 and " + MAX_MOCK_COUNT);
        }
        Random random = new Random(seed);
        StringBuilder json = new StringBuilder();
        json.append("{\n")
                .append("  \"version\": 1,\n")
                .append("  \"seed\": ").append(seed).append(",\n")
                .append("  \"books\": [\n");

        boolean needsComma = false;
        for (int index = 1; index <= mockCount; index++) {
            if (needsComma) json.append(",\n");
            appendMockBook(json, index, random);
            needsComma = true;
        }
        for (String[] book : curatedBooks()) {
            if (needsComma) json.append(",\n");
            appendCuratedBook(json, book);
            needsComma = true;
        }
        json.append("\n  ]\n}\n");
        return json.toString();
    }

    private static void appendMockBook(StringBuilder json, int index, Random random) {
        String title = TITLE_PREFIXES[random.nextInt(TITLE_PREFIXES.length)] + " "
                + TITLE_SUBJECTS[random.nextInt(TITLE_SUBJECTS.length)] + " " + index;
        String author = FIRST_NAMES[random.nextInt(FIRST_NAMES.length)] + " "
                + LAST_NAMES[random.nextInt(LAST_NAMES.length)];
        String category = CATEGORIES[random.nextInt(CATEGORIES.length)];
        String language = index % 3 == 0 ? "vi" : "en";
        json.append("    {\n")
                .append("      \"key\": \"mock-").append(String.format(Locale.ROOT, "%03d", index))
                .append("\",\n")
                .append("      \"title\": \"").append(escape(title)).append("\",\n")
                .append("      \"author\": \"").append(escape(author)).append("\",\n")
                .append("      \"description\": \"Development-only mock metadata for search and catalog demonstrations.\",\n")
                .append("      \"language\": \"").append(language).append("\",\n")
                .append("      \"category\": \"").append(category).append("\",\n")
                .append("      \"downloadCount\": ").append(100 + random.nextInt(9900)).append(",\n")
                .append("      \"published\": true,\n")
                .append("      \"hasEbook\": false,\n")
                .append("      \"hasPhysical\": ").append(index % 2 == 0).append(",\n")
                .append("      \"readable\": false\n")
                .append("    }");
    }

    private static void appendCuratedBook(StringBuilder json, String[] book) {
        json.append("    {\n")
                .append("      \"key\": \"").append(book[0]).append("\",\n")
                .append("      \"title\": \"").append(escape(book[1])).append("\",\n")
                .append("      \"author\": \"").append(escape(book[2])).append("\",\n")
                .append("      \"description\": \"").append(escape(book[3])).append("\",\n")
                .append("      \"language\": \"en\",\n")
                .append("      \"category\": \"").append(book[4]).append("\",\n")
                .append("      \"downloadCount\": 0,\n")
                .append("      \"published\": true,\n")
                .append("      \"hasEbook\": true,\n")
                .append("      \"hasPhysical\": false,\n")
                .append("      \"readable\": true,\n")
                .append("      \"readFormat\": \"EPUB\",\n")
                .append("      \"readUrl\": \"").append(book[5]).append("\",\n")
                .append("      \"rightsStatus\": \"APPROVED\"\n")
                .append("    }");
    }

    private static String[][] curatedBooks() {
        return new String[][] {
                {
                        "curated-alice",
                        "Alice's Adventures in Wonderland",
                        "Lewis Carroll",
                        "A public-domain demonstration EPUB from Project Gutenberg.",
                        "Fiction",
                        "https://www.gutenberg.org/cache/epub/11/pg11-images.epub"
                },
                {
                        "curated-pride-prejudice",
                        "Pride and Prejudice",
                        "Jane Austen",
                        "A public-domain demonstration EPUB from Project Gutenberg.",
                        "Fiction",
                        "https://www.gutenberg.org/cache/epub/1342/pg1342-images.epub"
                },
                {
                        "curated-frankenstein",
                        "Frankenstein; Or, The Modern Prometheus",
                        "Mary Wollstonecraft Shelley",
                        "A public-domain demonstration EPUB from Project Gutenberg.",
                        "Science fiction",
                        "https://www.gutenberg.org/cache/epub/84/pg84-images.epub"
                },
                {
                        "curated-sherlock",
                        "The Adventures of Sherlock Holmes",
                        "Arthur Conan Doyle",
                        "A public-domain demonstration EPUB from Project Gutenberg.",
                        "Mystery",
                        "https://www.gutenberg.org/cache/epub/1661/pg1661-images.epub"
                },
                {
                        "curated-tale-two-cities",
                        "A Tale of Two Cities",
                        "Charles Dickens",
                        "A public-domain demonstration EPUB from Project Gutenberg.",
                        "History",
                        "https://www.gutenberg.org/cache/epub/98/pg98-images.epub"
                },
                {
                        "curated-moby-dick",
                        "Moby-Dick; or, The Whale",
                        "Herman Melville",
                        "A public-domain demonstration EPUB from Project Gutenberg.",
                        "Adventure",
                        "https://www.gutenberg.org/cache/epub/2701/pg2701-images.epub"
                }
        };
    }

    private static int curatedBookCount() {
        return curatedBooks().length;
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static final class Arguments {
        final int mockCount;
        final long seed;
        final String output;

        Arguments(int mockCount, long seed, String output) {
            this.mockCount = mockCount;
            this.seed = seed;
            this.output = output;
        }

        static Arguments parse(String[] args) {
            int mockCount = DEFAULT_MOCK_COUNT;
            long seed = DEFAULT_SEED;
            String output = "app/src/androidTest/assets/demo_catalog.json";
            for (int index = 0; index < args.length; index++) {
                switch (args[index]) {
                    case "--count":
                        mockCount = Integer.parseInt(requireValue(args, ++index, "--count"));
                        break;
                    case "--seed":
                        seed = Long.parseLong(requireValue(args, ++index, "--seed"));
                        break;
                    case "--output":
                        output = requireValue(args, ++index, "--output");
                        break;
                    default:
                        throw new IllegalArgumentException("Unknown argument: " + args[index]);
                }
            }
            return new Arguments(mockCount, seed, output);
        }

        private static String requireValue(String[] args, int index, String option) {
            if (index >= args.length) throw new IllegalArgumentException("Missing value for " + option);
            return args[index];
        }
    }
}
