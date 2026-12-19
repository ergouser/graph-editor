package com.ergotech.grapheditor.model.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

public class GModelImplBeanInfo extends SimpleBeanInfo {
    private static final Logger LOGGER = LoggerFactory.getLogger(GModelImplBeanInfo.class);

    private final static Class<GModelImpl> beanClass = GModelImpl.class;

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor nodes = new PropertyDescriptor("nodes", beanClass, "getNodes", null);
            PropertyDescriptor connections = new PropertyDescriptor("connections", beanClass, "getConnections", null);

            return new PropertyDescriptor[] { nodes, connections };
        } catch (IntrospectionException e) {
            LOGGER.error("Could not describe the properties of {}", beanClass.getName(), e);
            return null;
        }
    }
}
