package es.upm.emse.absd.team2.agents.platform.behaviours.TribeAccountant;

import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.team2.agents.platform.TribeAccountant;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import es.upm.emse.absd.team2.ontology.actions.RequestTribeResourceAmount;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

import java.util.regex.Matcher;
import java.util.regex.Pattern;


@Log
public class HandleResourceInformationBehaviour extends CyclicBehaviour {

    private final TribeAccountant tribeAccountant;

    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();
    private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();
    private static final String LOG_PREFIX = TribeAccountant.getLOG_PREFIX();


    public HandleResourceInformationBehaviour(TribeAccountant tribeAccountant) {
        this.tribeAccountant = tribeAccountant;
    }

    @Override
    public void action() {

        MessageTemplate mt = MessageTemplate.MatchConversationId("tribe-resource-amount-request");

        ACLMessage msg = tribeAccountant.receive(mt);

        //TODO(Tom) use createReply but without causing NPE
        ACLMessage responseToUnitController = new ACLMessage();
        if (msg == null) {
            block();
            return;
        }

        try {
            Action action = (Action) tribeAccountant.getContentManager().extractContent(msg);

            if (action.getAction() instanceof RequestTribeResourceAmount requestTribeResourceAmount) {

                String tribeName = requestTribeResourceAmount.getTribeName();
                Integer tribeNumber = null;

                var TRIBE_PATTERN = Pattern.compile("Tribe(\\d+)Controller");

                Matcher matcher = TRIBE_PATTERN.matcher(tribeName);

                if (matcher.find()) {
                    tribeNumber = Integer.parseInt(matcher.group(1));
                } else {
                    throw new IllegalArgumentException("Could not extract tribe number from: " + tribeName);
                }

                var resources = tribeAccountant.getTribeResourcesMap().get(tribeNumber);

                if (tribeAccountant.enoughResourcesForUnitCreation(resources)) {
                    responseToUnitController.setPerformative(ACLMessage.AGREE);
                } else {
                    responseToUnitController.setPerformative(ACLMessage.REFUSE);
                }

                responseToUnitController.addReceiver(msg.getSender());
                responseToUnitController.setConversationId("tribe-resource-amount-reply");
                tribeAccountant.send(responseToUnitController);
            }


        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

