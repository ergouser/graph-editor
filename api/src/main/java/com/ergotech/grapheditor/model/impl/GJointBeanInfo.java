package com.ergotech.grapheditor.model.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

public class GJointBeanInfo extends SimpleBeanInfo {
    private static final Logger LOGGER = LoggerFactory.getLogger(GJointBeanInfo.class);

    private final static Class<GJointImpl> beanClass = GJointImpl.class;

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor x = new PropertyDescriptor("x", beanClass, "getX", "setX");
            PropertyDescriptor y = new PropertyDescriptor("y", beanClass, "getY", "setY");
            PropertyDescriptor connection = new PropertyDescriptor("connection", beanClass, "getConnection", "setConnection");

            return new PropertyDescriptor[] { x, y, connection };
        } catch (IntrospectionException e) {
            LOGGER.error("Could not describe the properties of {}", beanClass.getName(), e);
            return null;
        }
    }
}
