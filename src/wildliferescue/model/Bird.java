// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.model;

public class Bird extends Animal {

    public Bird(String species) {
        super(species);
    }

    @Override
    public AnimalCategory getCategory() {
        return AnimalCategory.BIRD;
    }

    @Override
    public String getRequiredSkill() {
        return "Bird handling";
    }
}
