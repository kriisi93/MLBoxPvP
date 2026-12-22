package hu.mlboxpvp.mine;

public enum TradeCategory {
    SWORDS("swords"),
    ARMOR("armor"),
    PICKAXES("pickaxes");

    private final String id;

    TradeCategory(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public static TradeCategory fromString(String raw) {
        if (raw == null) return null;
        return switch (raw.toLowerCase()) {
            case "swords", "sword", "kard", "kardok" -> SWORDS;
            case "armor", "armors", "szett", "szettek", "pancel", "páncél" -> ARMOR;
            case "pickaxes", "pickaxe", "csakany", "csákány", "csákányok" -> PICKAXES;
            default -> null;
        };
    }
}
