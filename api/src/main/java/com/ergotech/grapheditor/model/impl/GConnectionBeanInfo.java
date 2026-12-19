package com.ergotech.grapheditor.model.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

public class GConnectionBeanInfo extends SimpleBeanInfo {
  private static final Logger LOGGER = LoggerFactory.getLogger(GConnectionBeanInfo.class);

  private final static Class<GConnectionImpl> beanClass = GConnectionImpl.class;

  @Override
  public PropertyDescriptor[] getPropertyDescriptors() {
    try {
      PropertyDescriptor id = new PropertyDescriptor("id", beanClass, "getId", "setId");
      PropertyDescriptor type = new PropertyDescriptor("type", beanClass, "getType", "setType");
      PropertyDescriptor source = new PropertyDescriptor("source", beanClass, "getSource", "setSource");
      PropertyDescriptor target = new PropertyDescriptor("target", beanClass, "getTarget", "setTarget");
      PropertyDescriptor bidirectional = new PropertyDescriptor(
          "bidirectional", beanClass, "isBidirectional", "setBidirectional");
      //PropertyDescriptor joints = new PropertyDescriptor("joints", beanClass, "getJoints", null);

      return new PropertyDescriptor[] {id, type, source, target, bidirectional };
    } catch (IntrospectionException e) {
      LOGGER.error("Could not describe the properties of {}", beanClass.getName(), e);
      return null;
    }
  }
}
