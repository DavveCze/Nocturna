package cz.wolfyr.nocturna.core.skill;

/**
 * Strategy for evaluating parent ability prerequisites.
 */
public enum ParentRequirement {
    /**
     * All parent abilities must be unlocked.
     */
    ALL,

    /**
     * At least one parent ability must be unlocked.
     */
    ANY
}
