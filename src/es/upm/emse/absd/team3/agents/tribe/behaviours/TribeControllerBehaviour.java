package es.upm.emse.absd.team3.agents.tribe.behaviours;

import es.upm.emse.absd.team3.agents.tribe.AgTribeController;
import jade.core.behaviours.SequentialBehaviour;

public class TribeControllerBehaviour extends SequentialBehaviour {
    private final AgTribeController agent;
    public TribeControllerBehaviour(AgTribeController agent)
    {
        super(agent);
        this.agent = agent;
        addSubBehaviour(new TribeStartupBehaviour(agent));
        addSubBehaviour(new TribeGameBehaviour(agent));
    }
}
