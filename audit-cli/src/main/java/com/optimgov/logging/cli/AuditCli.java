package com.optimgov.logging.cli;

import picocli.CommandLine;
import java.util.Scanner;

/**
 * Point d'entrée du CLI d'audit.
 *
 * Deux modes d'exécution :
 * <ul>
 *   <li><b>Mode direct</b> : arguments passés en ligne de commande ({@code audit log ...}).</li>
 *   <li><b>Mode interactif</b> : sans argument, ouvre un shell {@code audit>} qui lit les
 *       commandes ligne par ligne jusqu'à {@code exit}/{@code quit}.</li>
 * </ul>
 */
public class AuditCli {

    /**
     * Démarre le CLI : exécute directement les arguments s'il y en a,
     * sinon lance le shell interactif.
     *
     * @param args arguments de la ligne de commande (peut être vide)
     */
    public static void main(String[] args) {

        CommandLine cmd = new CommandLine(new AuditCommand());

        cmd.setExecutionExceptionHandler((ex, cmd_, parseResult) -> {
            System.err.println("❌ Erreur: " + ex.getMessage());
            return 1;
        });

        // ─── Mode normal : arguments passés directement en ligne de commande ───
        if (args.length > 0) {
            int exitCode = cmd.execute(args);
            System.exit(exitCode);
        }

        // ─── Mode interactif : aucun argument → on lance le shell ───
        printBanner();
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("\naudit> ");

            String line = scanner.nextLine().trim();

            // Ignorer les lignes vides
            if (line.isEmpty()) {
                continue;
            }

            // Quitter
            if (line.equalsIgnoreCase("exit") || line.equalsIgnoreCase("quit")) {
                System.out.println("👋 Au revoir!");
                break;
            }

            // Commande "help" seule → afficher l'aide générale
            if (line.equalsIgnoreCase("help")) {
                cmd.usage(System.out);
                continue;
            }

            // Découper la ligne en arguments en respectant les guillemets
            // ex: log --source AUTH "mon message avec espaces"
            String[] shellArgs = splitArgs(line);

            // Exécuter la commande
            cmd.execute(shellArgs);
        }

        scanner.close();
    }

    /**
     * Affiche la bannière d'accueil du mode interactif sur la sortie standard.
     */
    private static void printBanner() {
        System.out.println("╔═══════════════════════════════════════════════════╗");
        System.out.println("║   Système de Journalisation Auditable             ║");
        System.out.println("║   Version: 1.0.0                                  ║");
        System.out.println("╠═══════════════════════════════════════════════════╣");
        System.out.println("║  Commandes disponibles:                           ║");
        System.out.println("║    help                → aide générale            ║");
        System.out.println("║    log --help          → aide commande log        ║");
        System.out.println("║    audit-all --help    → aide audit global        ║");
        System.out.println("║    audit-source --help → aide audit par source    ║");
        System.out.println("║    verify --help       → aide vérification        ║");
        System.out.println("║    exit / quit         → quitter                  ║");
        System.out.println("╚═══════════════════════════════════════════════════╝");
    }

    /**
     * Découpe une ligne de commande en tableau d'arguments,
     * en respectant les chaînes entre guillemets doubles.
     *
     * Exemple :
     *   log --source AUTH "User logged in"
     *   → ["log", "--source", "AUTH", "User logged in"]
     *
     * @param line la ligne saisie dans le shell interactif
     * @return les arguments découpés, prêts à être passés à {@link CommandLine#execute(String...)}
     */
    private static String[] splitArgs(String line) {
        java.util.List<String> args = new java.util.ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (c == '"') {
                // Basculer le mode guillemets (sans inclure le guillemet lui-même)
                inQuotes = !inQuotes;
            } else if (c == ' ' && !inQuotes) {
                // Espace hors guillemets → séparateur d'argument
                if (current.length() > 0) {
                    args.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(c);
            }
        }

        // Dernier argument
        if (current.length() > 0) {
            args.add(current.toString());
        }

        return args.toArray(new String[0]);
    }
}
