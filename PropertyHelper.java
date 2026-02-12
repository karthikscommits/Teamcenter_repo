package com.teamcenter.hello;
import com.teamcenter.services.strong.core.DataManagementService;
import com.teamcenter.soa.client.Connection;
import com.teamcenter.soa.client.model.ModelObject;
import com.teamcenter.soa.exceptions.NotLoadedException;

public class PropertyHelper {
    private DataManagementService dmService;

    public PropertyHelper(Connection connection) {
        dmService = DataManagementService.getService(connection);
    }

    public void loadProperties(ModelObject obj, String... propNames) {
        dmService.getProperties(new ModelObject[]{obj}, propNames);
    }

    public String getStringProperty(ModelObject obj, String propName) {
        try {
            return obj.getPropertyObject(propName).getStringValue();
        } catch (NotLoadedException e) {
            System.err.println("Property " + propName + " not loaded for object: " + obj);
            return null;
        }
    }
}
