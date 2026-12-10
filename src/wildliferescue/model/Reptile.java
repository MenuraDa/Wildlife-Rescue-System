package wildliferescue.model;

public class Reptile extends Animal {

    public Reptile(String species) {
        super(species);
    }

    @Override
    public AnimalCategory getCategory() {
        return AnimalCategory.REPTILE;
    }

    @Override
    public String getRequiredSkill() {
        return "Reptile handling";
    }

    @Override
    public String getHandlingAdvice() {
        return "Keep a safe distance. Use snake tongs or a hook if needed.";
    }
}
