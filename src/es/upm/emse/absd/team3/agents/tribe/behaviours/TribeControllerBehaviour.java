package es.upm.emse.absd.team3.agents.tribe.behaviours;

import jade.core.behaviours.SequentialBehaviour;

public class TribeControllerBehaviour extends SequentialBehaviour {
    public TribeControllerBehaviour() {
        addSubBehaviour(new TribeStartupBehaviour());
    }
}
