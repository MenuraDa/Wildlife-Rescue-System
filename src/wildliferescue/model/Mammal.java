package wildliferescue.model;

public class Mammal extends Animal {

    public Mammal(String species) {
        super(species);
    }

    @Override
    public AnimalCategory getCategory() {
        return AnimalCategory.MAMMAL;
    }

    @Override
    public String getRequiredSkill() {
        return "Mammal handling";
    }

    @Override
    public String getHandlingAdvice() {
        return "Use gloves and a carrier. Watch for bites and scratches.";
    }
}
