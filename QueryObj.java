package com.teamcenter.hello;



import com.teamcenter.clientx.AppXSession;
import com.teamcenter.schemas.soa._2006_03.exceptions.ServiceException;

//Include the Saved Query Service Interface
import com.teamcenter.services.strong.query.SavedQueryService;

// Input and output structures for the service operations
// Note: the different namespace from the service interface
import com.teamcenter.services.strong.query._2006_03.SavedQuery.GetSavedQueriesResponse;
import com.teamcenter.services.strong.query._2007_09.SavedQuery.SavedQueriesResponse;
import com.teamcenter.services.strong.query._2008_06.SavedQuery.QueryInput;
import com.teamcenter.services.strong.query._2007_09.SavedQuery.QueryResults;

import com.teamcenter.services.strong.core.DataManagementService;

import com.teamcenter.soa.client.model.ModelObject;
import com.teamcenter.soa.client.model.Property;
import com.teamcenter.soa.client.model.ServiceData;
import com.teamcenter.soa.client.model.strong.ImanQuery;
import com.teamcenter.soa.client.model.strong.WorkspaceObject;

public class QueryObj {

    /**
     * Perform a simple query of the database
     */
    public ModelObject[] queryItems(String itemId) {

        ImanQuery query = null;
        SavedQueryService queryService = SavedQueryService.getService(AppXSession.getConnection());
        DataManagementService dmService= DataManagementService.getService(AppXSession.getConnection());

        try {
            // Get all saved queries
            GetSavedQueriesResponse savedQueries = queryService.getSavedQueries();
            if (savedQueries.queries.length == 0) {
                System.out.println("There are no saved queries in the system.");
                return new ModelObject[0];
            }

            // Find query called 'Item ID'
            for (int i = 0; i < savedQueries.queries.length; i++) {
                if (savedQueries.queries[i].name.equals("Item ID")) {
                    query = savedQueries.queries[i].query;
                    break;
                }
            }
        } catch (ServiceException e) {
            System.out.println("GetSavedQueries service request failed.");
            e.printStackTrace();
            return new ModelObject[0];
        }

        if (query == null) {
            System.out.println("There is not an 'Item ID' query.");
            return new ModelObject[0];
        }

        try {
            QueryInput savedQueryInput[] = new QueryInput[1];
            savedQueryInput[0] = new QueryInput();
            savedQueryInput[0].query = query;
            savedQueryInput[0].maxNumToReturn = 25;
            savedQueryInput[0].limitList = new ModelObject[0];
            savedQueryInput[0].entries = new String[]{"Item ID"};
            savedQueryInput[0].values = new String[]{ itemId };

            SavedQueriesResponse savedQueryResult = queryService.executeSavedQueries(savedQueryInput);
            QueryResults found = savedQueryResult.arrayOfResults[0];

            if (found.objectUIDS.length == 0) {
                System.out.println("No items found for Item ID: " + itemId);
                return new ModelObject[0];
            }

            // Load objects
            ServiceData sd = dmService.loadObjects(found.objectUIDS);
            ModelObject[] foundObjs = new ModelObject[sd.sizeOfPlainObjects()];
            for (int k = 0; k < sd.sizeOfPlainObjects(); k++) {
                foundObjs[k] = sd.getPlainObject(k);
            }

            return foundObjs;

        } catch (Exception e) {
            System.out.println("ExecuteSavedQuery service request failed.");
            e.printStackTrace();
            return new ModelObject[0];
        }
    }
}
