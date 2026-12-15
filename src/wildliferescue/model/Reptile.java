// Name: Menura Panditharathna | RGU ID: 2522800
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
}
