//==================================================
//
//  Copyright 2022 Siemens Digital Industries Software
//
//==================================================

package com.teamcenter.hello;

import com.teamcenter.clientx.AppXSession;
import com.teamcenter.soa.client.model.ModelObject;
import com.teamcenter.soa.client.model.strong.User;



/**
 * This sample client application demonstrates some of the basic features of the
 * Teamcenter Services framework and a few of the services.
 *
 * An instance of the Connection object is created with implementations of the
 * ExceptionHandler, PartialErrorListener, ChangeListener, and DeleteListeners
 * intefaces. This client application performs the following functions:
 * 1. Establishes a session with the Teamcenter server
 * 2. Display the contents of the Home Folder
 * 3. Performs a simple query of the database
 * 4. Create, revise, and delete an Item
 *
 */
public class Hello
{

    /**
     * @param args   -help or -h will print out a Usage statement
     */
    public static void main(String[] args)
    {
        if (args.length > 0)
        {
            if (args[0].equals("-help") || args[0].equals("-h"))
            {
                System.out.println("usage: java  [-Dhost=HostAdress] [-Dsso=SsoURL  -DappID=AppID] com.teamcenter.hello.Hello"); 
                System.out.println("Where:");
                System.out.println("   host:        The address of the Teacmenter server to conect to, supported protocols:");
                System.out.println("                HTTP(S):  http://localhost:7001/tc");
                System.out.println("                TCCS:     tccs://env_name  Will connect to Teamcenter using the specified environment name");
                System.out.println("                TCCS:     tccs             Will query the TCCS module for available environments");
                System.out.println("                                           TCCS options require the TCCS module to be installed (FMS_HOME environment variable set).");
                System.out.println("                                           If the given TCCS environment is configured with SSO those settings will be used.");
                System.out.println("                If this option is not provided, the client will default to http://localhost:7001/tc.");
                System.out.println("   sso:         The SSO URL, login prompt will be through SSO");
                System.out.println("   appID:       The SSO application ID.");
                System.out.println("                If the SSO arguments are not provided, the client will prompt for credentials at the console.");
                System.exit(0);
            }
        }

        AppXSession.getConfigurationFromTCCS();
        String serverHost = AppXSession.getOptionalArg( "host",  "http://localhost:7001/tc");
        String ssoURL     = AppXSession.getOptionalArg( "sso",   "");
        String appID      = AppXSession.getOptionalArg( "appID", "");



        AppXSession   session = new AppXSession(serverHost, ssoURL, appID);
        // HomeFolder   home = new HomeFolder();
        //Query       query = new Query();
        //DataManagement dm = new DataManagement();





        // Establish a session with the Teamcenter Server
        User user = session.login();

        // Using the User object returned from the login service request
        // display the contents of the Home Folder
        //home.listHomeFolder(user);
        
        // Perform a simple query of the database
       //query.queryItems();

        // Perform some basic data management functions
        //dm.createReviseAndDelete();
        QueryObj query1 = new QueryObj();
        ModelObject[] foundObjs = query1.queryItems("4D00003");
        
        
        if (foundObjs.length > 0) {
            PropertyHelper helper = new PropertyHelper(AppXSession.getConnection());

            // Load properties
            helper.loadProperties(foundObjs[0], "item_id", "object_name");

            String itemId = helper.getStringProperty(foundObjs[0], "item_id");
            String objname = helper.getStringProperty(foundObjs[0], "object_name");

            System.out.println("Item ID: " + itemId);
            System.out.println("Name: " + objname);
        }

        // Terminate the session with the Teamcenter server
        //session.logout();

    }

}
