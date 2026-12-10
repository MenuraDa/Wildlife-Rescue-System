package wildliferescue.model;

// Abstract parent of Bird, Reptile and Mammal
public abstract class Animal {
    private String species;  // e.g. Pigeon

    protected Animal(String species) {
        if (species == null || species.isBlank()) {
            species = "Unknown";
        }
        this.species = species.trim();
    }

    public String getSpecies() {
        return species;
    }

    // Implemented by each subclass
    public abstract AnimalCategory getCategory();

    public abstract String getRequiredSkill();

    public abstract String getHandlingAdvice();

    @Override
    public String toString() {
        return getCategory() + " (" + species + ")";
    }
}
