package de.sdlc.lodestar.idea;

import java.util.UUID;

public class IdeaNotFoundException extends RuntimeException {
    public IdeaNotFoundException(UUID id) {
        super("Idea not found: " + id);
    }
}
