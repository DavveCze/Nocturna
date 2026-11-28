package cz.wolfyr.nocturna.core.skill;

public enum AbilityBranch {
    CORE("core"),
    ATTACK("attack"),
    DEFENSE("defense"),
    SUPPORT("support");

    private final String id;

    AbilityBranch(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}
