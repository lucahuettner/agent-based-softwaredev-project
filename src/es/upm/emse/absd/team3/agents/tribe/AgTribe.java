package es.upm.emse.absd.team3.agents.tribe;

import static es.upm.emse.absd.Utils.ANSI_CYAN;
import static es.upm.emse.absd.Utils.register;

import es.upm.emse.absd.team3.agents.tribe.behaviours.AnswerBehaviour;
import jade.core.Agent;
import lombok.extern.java.Log;

@Log
public class AgTribe extends Agent {

    protected void setup() {
        log.info(ANSI_CYAN + this.getLocalName() + ": I'm alive!!!");
//        addBehaviour(new AnswerBehaviour(this, 2000));
        register(this, "tribe");
        try {
            var cc = getContainerController();
            // Tribe Controller
            cc.createNewAgent("TribeController_" + getLocalName(), AgTribeController.class.getName(), null).start();

            // Accountant (future)
            // cc.createNewAgent("TribeAccountant-" + getLocalName(), AgTribeAccountant.class.getName(), null).start();
        } catch (Exception e) {
            log.severe(getLocalName() + ": Failed to start tribe roles - " + e.getMessage());
        }
    }
}

