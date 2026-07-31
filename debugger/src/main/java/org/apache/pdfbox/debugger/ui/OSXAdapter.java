/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.pdfbox.debugger.ui;

import java.awt.Desktop;
import java.awt.desktop.OpenFilesEvent;
import java.awt.desktop.OpenFilesHandler;
import java.awt.desktop.QuitHandler;
import java.awt.desktop.QuitResponse;
import java.io.File;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Hooks existing quit / open-file functionality into handlers for the Mac OS X
 * application menu using the Java 11 {@link Desktop} API.
 */
public final class OSXAdapter
{
    private OSXAdapter()
    {
    }

    /**
     * Install a quit handler. The supplied method should perform application shutdown.
     *
     * @param target object that owns the quit handler method
     * @param quitHandler zero-arg method invoked on quit
     */
    public static void setQuitHandler(final Object target, final Method quitHandler)
    {
        try
        {
            Desktop.getDesktop().setQuitHandler(new QuitHandler()
            {
                @Override
                public void handleQuitRequestWith(java.awt.desktop.QuitEvent e, QuitResponse response)
                {
                    try
                    {
                        quitHandler.invoke(target);
                    }
                    catch (ReflectiveOperationException ex)
                    {
                        new ErrorDialog(ex).setVisible(true);
                    }
                    response.performQuit();
                }
            });
        }
        catch (Exception ex)
        {
            new ErrorDialog(ex).setVisible(true);
        }
    }

    /**
     * Install an open-files handler. The supplied method receives the absolute path of the first file.
     *
     * @param target object that owns the file handler method
     * @param fileHandler one-arg String method invoked with the file path
     */
    public static void setFileHandler(Object target, Method fileHandler)
    {
        try
        {
            Desktop.getDesktop().setOpenFileHandler(new OpenFilesHandler()
            {
                @Override
                public void openFiles(OpenFilesEvent e)
                {
                    List<File> files = e.getFiles();
                    if (files == null || files.isEmpty())
                    {
                        return;
                    }
                    try
                    {
                        fileHandler.invoke(target, files.get(0).getAbsolutePath());
                    }
                    catch (ReflectiveOperationException ex)
                    {
                        throw new RuntimeException(ex);
                    }
                }
            });
        }
        catch (Exception ex)
        {
            new ErrorDialog(ex).setVisible(true);
        }
    }
}
