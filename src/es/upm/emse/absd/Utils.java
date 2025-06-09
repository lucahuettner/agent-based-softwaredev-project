package es.upm.emse.absd;

import jade.core.AID;
import jade.core.Agent;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;
import lombok.extern.java.Log;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

@Log
public final class Utils {

    public static final String TRIBE_0 = "Tribe-0";
    public static final String TRIBE_1 = "Tribe-1";
    public static final String TRIBE_2 = "Tribe-2";
    public static final String TRIBE_3 = "Tribe-3";
    public static final String TRIBE_4 = "Tribe-4";
    public static final String TRIBE_5 = "Tribe-5";
    public static final String TRIBE_6 = "Tribe-6";

    public static final String ANSI_RESET = "\u001B[0m";
    public static final String ANSI_BLACK = "\u001B[30m";
    public static final String ANSI_RED = "\u001B[31m";
    public static final String ANSI_GREEN = "\u001B[32m";   //registration manager
    public static final String ANSI_YELLOW = "\u001B[33m";  //map manager
    public static final String ANSI_BLUE = "\u001B[34m";    //phase manager
    public static final String ANSI_PURPLE = "\u001B[35m";  //tribe accountant
    public static final String ANSI_CYAN = "\u001B[36m";
    public static final String ANSI_WHITE = "\u001B[37m";

    public static final String ANSI_ORANGE = "\u001B[38;5;208m"; // tribe controller
    public static final String ANSI_MAGENTA = "\u001B[38;5;129m"; // light magenta
    public static final String ANSI_AQUA_BLUE  = "\u001B[38;5;45m";  // building manager
    public static final String ANSI_BRIGHT_YELLOW = "\u001B[38;5;226m"; // bright yellow
    public static final String ANSI_GREENISH  = "\u001B[38;5;34m";  // greenish
    public static final String ANSI_DEEP_ORANGE = "\u001B[38;5;202m"; // deep orange
    public static final String ANSI_RESETGRAY = "\u001B[0m";
    public static final String ANSI_DARKGREEN = "\u001B[38;5;22m"; // dark green

    public static final String PHASE_MANAGER = "phaseManager";
    public static final String REGISTRATION_MANAGER = "registrationManager";
    public static final String TRIBE_ACCOUNTANT = "tribeAccountant";
    public static final String BUILDING_MANAGER = "buildingManager";
    public static final String SCORE_MANAGER = "scoreManager";
    public static final String UNIT_MANAGER = "unitManager";
    public static final String RESOURCE_MANAGER = "resourceManager";
    public static final String MAP_MANAGER = "mapManager";

    public static final String UNIT_CONTROLLER = "unitController";
    public static final String TRIBE_CONTROLLER = "tribeController";

    //Conversation IDs for shared communication
    public static final String REVEAL_CELL_INFORM = "revealCellInform";
    public static final String COLLECT_RESOURCE_REQUEST = "collectResourceRequest";
    public static final String MOVE_REQUEST = "moveRequest";
    public static final String ALLOCATE_UNIT_INFORM = "allocateUnitInform";
    public static final String DISTRIBUTE_MAP_INFORM = "distributeMapInform";
    public static final String ASSIGN_NEW_UNIT_INFORM = "assignNewUnitInform";
    public static final String CHANGE_PHASE_SUBSCRIBE = "changePhaseSubscribe";
    public static final String INITIAL_RESOURCES_INFORM = "initialResourcesInform";
    public static final String REGISTER_REQUEST = "registerRequest";

    private static int cidCnt = 0;
    private static String cidBase;


    // used for UnitManager-UnitController Conversation
    public static final String MOVE = "Move";
    public static final String COLLECT = "CollectResource";
    public static final String BUILD = "Build";
    public static final String UNIT_CREATION = "UnitCreation";

    private static final String CONFIG_FILE = "game-config.properties";
    private static Properties properties = new Properties();

    // Static block to load properties once
    static {
        try (FileInputStream fis = new FileInputStream(CONFIG_FILE)) {
            properties.load(fis);
        } catch (IOException e) {
            System.err.println("Error loading config file: " + e.getMessage());
        }
    }


    /**
     * Retrieves a property value by key.
     * @param key The property key.
     * @return The property value or null if not found.
     */
    public static String getConfigProperty(String key) {
        return properties.getProperty(key);
    }

    /**
     * Generate a Conversation ID for identifying messages.
     * @param agent the initialising agent of the conversation.
     * @return the CID.
     */
    public static String genCID(Agent agent)
    {
        if (cidBase==null) {
            cidBase = agent.getLocalName() + agent.hashCode() +
                System.currentTimeMillis()%10000 + "_";
        }
        return  cidBase + (cidCnt++);
    }

    /**
     * Returns an ACLMessage with content ready to be sent to a destination.
     * @param origin the initialising agent of the conversation.
     * @param perf the message performative.
     * @param content the message.
     * @param dest identification of the destination agent.
     * @return the message ready to be sent.
     */
    public static ACLMessage newMsg(Agent origin, int perf, String content, AID dest)
    {
        ACLMessage msg = newMsg(origin, perf);
        if (dest != null) msg.addReceiver(dest);
        msg.setContent( content );
        return msg;
    }

    /**
     * Returns an ACLMessage for a concrete Agent with a concrete performative and an unique CID
     * @param origin the initialising agent of the conversation.
     * @param perf the message performative.
     * @return the configured message
     */
    public static ACLMessage newMsg(Agent origin, int perf)
    {
        ACLMessage msg = new ACLMessage(perf);
        msg.setConversationId(genCID(origin));
        return msg;
    }

    /**
     * Returns true if the agent is registered in the DFService.
     * @param agent the agent.
     * @param type the service.
     * @return true if the agent is registered, false otherwise.
     */
    public static boolean register(Agent agent, String type)
    {
        ServiceDescription sd  = new ServiceDescription();
        sd.setType(type);
        sd.setName(agent.getLocalName());
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(agent.getAID());
        dfd.addServices(sd);

        try {
            DFService.register(agent, dfd );
            return true;
        }
        catch (FIPAException fe) {
            fe.printStackTrace();
            return false;
        }
    }

    /**
     * Deregister the agent from all attached services.
     * @param agent the agent.
     */
    public static void deregister(Agent agent) {
        try { DFService.deregister(agent); }
        catch (Exception e) { e.printStackTrace(); }
    }

    /**
     * The agent obtains a list of agents that offer a concrete service.
     * @param agent the agent who searches in the yellow pages
     * @param service the service.
     * @return the ID array of agents attached to the service.
     */
    public static AID[] searchDF(Agent agent, String service)
    {
        DFAgentDescription dfd = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setType( service );
        dfd.addServices(sd);

        try
        {
            DFAgentDescription[] result = DFService.search(agent, dfd);
            AID[] agents = new AID[result.length];
            for (int i=0; i<result.length; i++)
                agents[i] = result[i].getName();
            return agents;

        }
        catch (FIPAException e) { return null; }

    }

    public static AID findAgentOrTerminate(Agent ourAgent, String serviceType, String agentName) {
        AID[] agents = Utils.searchDF(ourAgent, serviceType);
        if (agents != null && agents.length > 0) {
            return agents[0];
        } else {
            log.severe(ANSI_RED + ourAgent.getLocalName() + ": No " + agentName + " found!" + ANSI_RESETGRAY);
            ourAgent.doDelete();
            return null;
        }
    }


}
