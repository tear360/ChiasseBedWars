package fr.chiasse.bedwars.mapgen;

import java.util.ArrayList;
import java.util.List;

/**
 * Resultat de la validation automatique d'une map.
 */
public final class ValidationResult {

    private final List<String> errors = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();
    private final List<String> notes = new ArrayList<>();

    public void error(String message) {
        errors.add(message);
    }

    public void warn(String message) {
        warnings.add(message);
    }

    public void note(String message) {
        notes.add(message);
    }

    public boolean valid() {
        return errors.isEmpty();
    }

    public List<String> errors() {
        return List.copyOf(errors);
    }

    public List<String> warnings() {
        return List.copyOf(warnings);
    }

    public List<String> notes() {
        return List.copyOf(notes);
    }

    public String report() {
        StringBuilder builder = new StringBuilder();
        builder.append(valid() ? "MAP VALIDE" : "MAP INVALIDE");
        builder.append(" (").append(errors.size()).append(" erreur(s), ")
                .append(warnings.size()).append(" avertissement(s))");
        for (String note : notes) {
            builder.append("\n  - ").append(note);
        }
        for (String warning : warnings) {
            builder.append("\n  ! ").append(warning);
        }
        for (String error : errors) {
            builder.append("\n  X ").append(error);
        }
        return builder.toString();
    }

    @Override
    public String toString() {
        return report();
    }
}
