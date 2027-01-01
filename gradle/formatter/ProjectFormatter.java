import com.google.googlejavaformat.java.Formatter;
import com.google.googlejavaformat.java.ImportOrderer;
import com.google.googlejavaformat.java.JavaFormatterOptions;
import com.google.googlejavaformat.java.RemoveUnusedImports;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.DoWhileLoopTree;
import com.sun.source.tree.EnhancedForLoopTree;
import com.sun.source.tree.ForLoopTree;
import com.sun.source.tree.IfTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.StatementTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.tree.WhileLoopTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreeScanner;
import com.sun.source.util.Trees;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import javax.tools.JavaCompiler;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

/** Four-space Java layout with one parameter per line only on multi-parameter declarations. */
public final class ProjectFormatter {
    private static final int LINE_LIMIT = 120;
    private static final JavaFormatterOptions.Style STYLE = JavaFormatterOptions.Style.AOSP;
    private static final Formatter FORMATTER =
            new Formatter(JavaFormatterOptions.builder().style(STYLE).formatJavadoc(false).build());

    public static void main(String[] arguments) throws Exception {
        boolean write = arguments[0].equals("--write");
        var changes = new LinkedHashMap<Path, String>();
        int checked = 0;
        for (int index = 1; index < arguments.length; index++) {
            Path root = Path.of(arguments[index]);
            if (!Files.isDirectory(root)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(root)) {
                for (Path path :
                        files.filter(file -> file.toString().endsWith(".java")).sorted().toList()) {
                    String source = Files.readString(path);
                    String formatted;
                    try {
                        formatted = format(path, source);
                    } catch (Exception error) {
                        throw new IllegalStateException("Cannot format " + path, error);
                    }
                    if (!formatted.equals(source)) {
                        changes.put(path, formatted);
                    }
                    checked++;
                }
            }
        }
        // Only start writing once every file has parsed successfully.
        if (!write && !changes.isEmpty()) {
            changes.keySet().forEach(System.err::println);
            throw new IllegalStateException("Run gradlew formatJava to format " + changes.size() + " files.");
        }
        for (Map.Entry<Path, String> change : changes.entrySet()) {
            Files.writeString(change.getKey(), change.getValue());
        }
        System.out.println("Checked " + checked + " Java files. Formatted " + changes.size() + ".");
    }

    private static String format(
            Path path,
            String original
    ) throws Exception {
        String newline = original.contains("\r\n") ? "\r\n" : "\n";
        String source = original.replace("\r\n", "\n");
        source = RemoveUnusedImports.removeUnusedImports(source);
        source = ImportOrderer.reorderImports(source, STYLE);
        String formatted = FORMATTER.formatSource(source);
        return formatLayout(path, formatted).replace("\n", newline);
    }

    private record Edit(int start, int end, String replacement) {}

    // Use javac source positions so annotations, generic commas, lambdas and calls stay intact.
    private static String formatLayout(
            Path path,
            String source
    ) throws Exception {
        var file =
                new SimpleJavaFileObject(path.toUri(), SimpleJavaFileObject.Kind.SOURCE) {
                    @Override
                    public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                        return source;
                    }
                };
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        try (StandardJavaFileManager manager = compiler.getStandardFileManager(null, null, null)) {
            var task = (JavacTask) compiler.getTask(null, manager, null, List.of("-proc:none"), null, List.of(file));
            CompilationUnitTree unit = task.parse().iterator().next();
            SourcePositions positions = Trees.instance(task).getSourcePositions();
            // Nested bodies can end at the same semicolon. Insert every closing brace
            // at that offset, then reparse to get fresh positions for line wrapping.
            var braces = new TreeMap<Integer, String>();
            new TreeScanner<Void, Void>() {
                private void wrap(StatementTree body) {
                    if (body == null || body.getKind() == Tree.Kind.BLOCK) {
                        return;
                    }
                    int start = (int) positions.getStartPosition(unit, body);
                    int end = (int) positions.getEndPosition(unit, body);
                    braces.merge(start, "{ ", String::concat);
                    braces.merge(end, " }", String::concat);
                }

                @Override
                public Void scan(
                        Tree tree,
                        Void unused
                ) {
                    switch (tree) {
                        case IfTree branch -> {
                            wrap(branch.getThenStatement());
                            // Preserve else-if chains. Each branch gets its own block.
                            if (!(branch.getElseStatement() instanceof IfTree)) {
                                wrap(branch.getElseStatement());
                            }
                        }
                        case ForLoopTree loop -> wrap(loop.getStatement());
                        case EnhancedForLoopTree loop -> wrap(loop.getStatement());
                        case WhileLoopTree loop -> wrap(loop.getStatement());
                        case DoWhileLoopTree loop -> wrap(loop.getStatement());
                        case null, default -> {}
                    }
                    return super.scan(tree, unused);
                }
            }.scan(unit, null);
            if (!braces.isEmpty()) {
                var braced = new StringBuilder(source);
                braces.descendingMap().forEach((offset, text) -> braced.insert(offset.intValue(), text));
                return formatLayout(path, FORMATTER.formatSource(braced.toString()));
            }

            List<Edit> edits = new ArrayList<>();
            new TreeScanner<Void, Void>() {
                @Override
                public Void scan(
                        Tree tree,
                        Void unused
                ) {
                    if (tree != null
                            && switch (tree.getKind()) {
                                case VARIABLE -> ((VariableTree) tree).getInitializer() != null;
                                case EXPRESSION_STATEMENT, RETURN, THROW -> true;
                                default -> false;
                            }) {
                        compactStatement(tree);
                    }
                    return super.scan(tree, unused);
                }

                // Only remove line breaks in complete statements. Keep blocks, comments,
                // annotations, array initializers and text blocks in their original layout.
                private void compactStatement(Tree tree) {
                    int start = (int) positions.getStartPosition(unit, tree);
                    int end = (int) positions.getEndPosition(unit, tree);
                    if (start < 0 || end <= start || source.charAt(end - 1) != ';') {
                        return;
                    }
                    String statement = source.substring(start, end);
                    if (!statement.contains("\n")
                            || statement.contains("{")
                            || statement.contains("//")
                            || statement.contains("/*")
                            || statement.contains("\"\"\"")
                            || statement.startsWith("@")) {
                        return;
                    }

                    int lineStart = source.lastIndexOf('\n', start) + 1;
                    int lineEnd = source.indexOf('\n', end);
                    if (lineEnd < 0) {
                        lineEnd = source.length();
                    }
                    if (!source.substring(lineStart, start).isBlank()) {
                        return;
                    }
                    String compact = statement.replaceAll("(?<=\\()\\n +|\\n +(?=[.)])", "").replaceAll("\\n +", " ");
                    if (start - lineStart + compact.length() + lineEnd - end <= LINE_LIMIT) {
                        edits.add(new Edit(start, end, compact));
                    }
                }

                @Override
                public Void visitMethod(
                        MethodTree method,
                        Void unused
                ) {
                    List<? extends VariableTree> parameters = method.getParameters();
                    if (!parameters.isEmpty()) {
                        boolean multiline = parameters.size() > 1;
                        int first = (int) positions.getStartPosition(unit, parameters.getFirst());
                        int opening = source.lastIndexOf('(', first);
                        int line = source.lastIndexOf('\n', opening) + 1;
                        String prefix = source.substring(line, opening);
                        String indent = prefix.substring(0, prefix.length() - prefix.stripLeading().length());
                        int previous = opening + 1;
                        for (VariableTree parameter : parameters) {
                            int start = (int) positions.getStartPosition(unit, parameter);
                            int gap = start;
                            while (gap > previous
                                    && Character.isWhitespace(source.charAt(gap - 1))) {
                                gap--;
                            }
                            // Never join a parameter to a preceding line comment.
                            if (multiline || gap == previous) {
                                edits.add(new Edit(gap, start, multiline ? "\n" + indent + "        " : ""));
                            }
                            previous = (int) positions.getEndPosition(unit, parameter);
                        }
                        int close = previous;
                        while (Character.isWhitespace(source.charAt(close))) {
                            close++;
                        }
                        if (source.charAt(close) == ')') {
                            edits.add(new Edit(previous, close, multiline ? "\n" + indent : ""));
                        }
                    }
                    return super.visitMethod(method, unused);
                }
            }.scan(unit, null);
            var result = new StringBuilder(source);
            for (Edit edit : edits.reversed()) {
                result.replace(edit.start(), edit.end(), edit.replacement());
            }
            return result.toString();
        }
    }
}
