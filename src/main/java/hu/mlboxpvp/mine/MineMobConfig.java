package hu.mlboxpvp.mine;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;

public final class MineMobConfig {

    private boolean enabled;
    private int blocksToSpawn;
    private EntityType entityType;
    private String name;
    private double maxHealth;
    private double attackDamage;
    private Material dropMaterial;
    private int dropMin;
    private int dropMax;
    private int despawnSeconds;

    public MineMobConfig(
            boolean enabled, int blocksToSpawn, EntityType entityType, String name,
            double maxHealth, double attackDamage, Material dropMaterial,
            int dropMin, int dropMax, int despawnSeconds
    ) {
        this.enabled = enabled;
        this.blocksToSpawn = Math.max(1, blocksToSpawn);
        this.entityType = entityType != null ? entityType : EntityType.ZOMBIE;
        this.name = name != null ? name : "&#f97316&lBánya Őrző";
        this.maxHealth = Math.max(1.0, maxHealth);
        this.attackDamage = Math.max(0.5, attackDamage);
        this.dropMaterial = dropMaterial != null ? dropMaterial : Material.LAPIS_LAZULI;
        this.dropMin = Math.max(1, dropMin);
        this.dropMax = Math.max(this.dropMin, dropMax);
        this.despawnSeconds = Math.max(15, despawnSeconds);
    }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public int getBlocksToSpawn() { return blocksToSpawn; }
    public void setBlocksToSpawn(int blocksToSpawn) { this.blocksToSpawn = Math.max(1, blocksToSpawn); }
    public EntityType getEntityType() { return entityType; }
    public void setEntityType(EntityType entityType) { this.entityType = entityType; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getMaxHealth() { return maxHealth; }
    public void setMaxHealth(double maxHealth) { this.maxHealth = Math.max(1.0, maxHealth); }
    public double getAttackDamage() { return attackDamage; }
    public void setAttackDamage(double attackDamage) { this.attackDamage = Math.max(0.5, attackDamage); }
    public Material getDropMaterial() { return dropMaterial; }
    public void setDropMaterial(Material dropMaterial) { this.dropMaterial = dropMaterial; }
    public int getDropMin() { return dropMin; }
    public void setDropMin(int dropMin) { this.dropMin = Math.max(1, dropMin); if (this.dropMax < this.dropMin) this.dropMax = this.dropMin; }
    public int getDropMax() { return dropMax; }
    public void setDropMax(int dropMax) { this.dropMax = Math.max(this.dropMin, dropMax); }
    public int getDespawnSeconds() { return despawnSeconds; }
    public void setDespawnSeconds(int despawnSeconds) { this.despawnSeconds = Math.max(15, despawnSeconds); }
}
