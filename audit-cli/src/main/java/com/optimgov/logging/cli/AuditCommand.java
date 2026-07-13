package com.optimgov.logging.cli;

import picocli.CommandLine.Command;
import picocli.CommandLine;

/**
 * Commande racine {@code audit}, point d'attache des sous-commandes
 * {@link LogCommand}, {@link VerifyCommand}, {@link AuditAllCommand} et {@link AuditSourceCommand}.
 * Invoquée sans sous-commande, elle affiche simplement l'aide (le banner du mode
 * interactif est géré séparément dans {@link AuditCli}).
 */
@Command(
        name = "audit",
        description = "CLI pour gérer les logs auditables",
        version = "1.0.0",
        subcommands = {
                LogCommand.class,
                VerifyCommand.class,
                AuditAllCommand.class,
                AuditSourceCommand.class
        },
        mixinStandardHelpOptions = true
)
public class AuditCommand implements Runnable {

    /**
     * Affiche l'aide générale lorsque {@code audit} est invoquée sans sous-commande.
     */
    @Override
    public void run() {
        // Ne rien faire ici, le banner est dans AuditCli
        new CommandLine(this).usage(System.out);
    }
}