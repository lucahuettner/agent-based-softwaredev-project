package es.upm.emse.absd.team2.agents.platform.behaviours.unitmanager;

import es.upm.emse.absd.ontology.actions.AllocateUnit;
import es.upm.emse.absd.team2.agents.platform.UnitManager;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import es.upm.emse.absd.team2.ontology.actions.TownHallRequest;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.behaviours.OneShotBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

@Log
public class HandleMapManagerReply extends OneShotBehaviour {

    private static final String LOG_PREFIX = UnitManager.getLOG_PREFIX();;
    private boolean conditionsMet;
    private final UnitManager unitManager;
    private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();

    public HandleMapManagerReply(UnitManager unitManager, boolean conditionsMet) {
        super();
        this.unitManager = unitManager;
        this.conditionsMet = conditionsMet;
    }

    @Override
    public void action() {

        MessageTemplate mt = MessageTemplate.and(
                MessageTemplate.MatchOntology(ontologyTeam2.getName()),
                MessageTemplate.MatchConversationId("town-hall-request")
        );


        ACLMessage msg = myAgent.blockingReceive(mt);

        if (msg != null) {
            try {
                Action action = (Action) unitManager.getContentManager().extractContent(msg);
                if (action.getAction() instanceof TownHallRequest townhallRequest) {
                    if (msg.getPerformative() == ACLMessage.AGREE) {
                        conditionsMet = true;
                    }
                    if (msg.getPerformative() == ACLMessage.FAILURE) {
                        conditionsMet = false;
                    }
                }
            } catch (Exception e) {
                log.severe(LOG_PREFIX + "Failed to parse town hall reply from MapManager: " + e.getMessage());
                e.printStackTrace();
            }
        } else {
            block();
        }
    }
}
