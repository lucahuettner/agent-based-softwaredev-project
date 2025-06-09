package es.upm.emse.absd.team3.agents.tribe.behaviours;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.ChangePhase;
import es.upm.emse.absd.ontology.concepts.NewPhase;
import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.*;

@Log
public abstract class PhaseListenerBehaviour extends CyclicBehaviour {

    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();
    private MessageTemplate template;

    public PhaseListenerBehaviour(Agent a) {
        super(a);
        myAgent.getContentManager().registerLanguage(codec);
        myAgent.getContentManager().registerOntology(ontology);
    }

    @Override
    public void onStart() {
        AID[] managers = searchDF(myAgent, Utils.PHASE_MANAGER);
        if (managers != null && managers.length > 0) {
            AID phaseManager = managers[0];
            template = MessageTemplate.MatchSender(phaseManager);

            ACLMessage subscribe = new ACLMessage(ACLMessage.SUBSCRIBE);
            subscribe.setLanguage(codec.getName());
            subscribe.setOntology(OntologyWOA.ONTOLOGY_NAME);
            subscribe.addReceiver(phaseManager);
            subscribe.setConversationId(genCID(myAgent));

            ChangePhase changePhase = new ChangePhase();

            try {
                myAgent.getContentManager().fillContent(subscribe, new Action(phaseManager, changePhase));
                myAgent.send(subscribe);
                log.info(ANSI_DARKGREEN + myAgent.getLocalName() + ": Sent SUBSCRIBE(ChangePhase) to " + phaseManager.getLocalName());
            } catch (Exception e) {
                e.printStackTrace();
            }
        } else {
            log.warning(myAgent.getLocalName() + ": Could not find phase-manager in DF.");
        }
    }

    @Override
    public void action() {
        if (template == null) {
            block();
            return;
        }

        ACLMessage msg = myAgent.receive(template);
        if (msg != null) {
            try {
                switch (msg.getPerformative()) {
                    case ACLMessage.AGREE:
                        log.info(ANSI_DARKGREEN + myAgent.getLocalName() + ": Subscription accepted by PhaseManager.");
                        break;
                    case ACLMessage.REFUSE:
                        log.warning(ANSI_RED + myAgent.getLocalName() + ": Subscription refused: " + msg.getContent());
                        break;
                    case ACLMessage.NOT_UNDERSTOOD:
                        log.warning(ANSI_RED + myAgent.getLocalName() + ": PhaseManager did not understand subscription.");
                        break;
                    case ACLMessage.INFORM:
                        if (OntologyWOA.ONTOLOGY_NAME.equals(msg.getOntology())) {
                            ContentElement ce = myAgent.getContentManager().extractContent(msg);
                            if (ce instanceof Action action && action.getAction() instanceof NewPhase newPhase) {
                                int phase = newPhase.getPhase();
                                log.info(ANSI_DARKGREEN + myAgent.getLocalName() + ": Received NewPhase(" + phase + ").");
                                onPhaseAdvance(phase);
                            }
                        }
                        break;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * Override this in the agent class to define behaviour when a phase changes.
     * @param phase int representing the new phase (0 = registration, 1 = match, 2 = score)
     */
    protected abstract void onPhaseAdvance(int phase);

}
