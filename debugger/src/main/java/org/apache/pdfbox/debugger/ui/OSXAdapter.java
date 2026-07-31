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
 * 
 */

/* 
 * This file includes code under the following terms:
 *
 *  Version: 2.0
 *  
 *  Disclaimer: IMPORTANT:  This Apple software is supplied to you by 
 *  Apple Inc. ("Apple") in consideration of your agreement to the
 *  following terms, and your use, installation, modification or
 *  redistribution of this Apple software constitutes acceptance of these
 *  terms.  If you do not agree with these terms, please do not use,
 *  install, modify or redistribute this Apple software.
 *  
 *  In consideration of your agreement to abide by the following terms, and
 *  subject to these terms, Apple grants you a personal, non-exclusive
 *  license, under Apple's copyrights in this original Apple software (the
 *  "Apple Software"), to use, reproduce, modify and redistribute the Apple
 *  Software, with or without modifications, in source and/or binary forms;
 *  provided that if you redistribute the Apple Software in its entirety and
 *  without modifications, you must retain this notice and the following
 *  text and disclaimers in all such redistributions of the Apple Software. 
 *  Neither the name, trademarks, service marks or logos of Apple Inc. 
 *  may be used to endorse or promote products derived from the Apple
 *  Software without specific prior written permission from Apple.  Except
 *  as expressly stated in this notice, no other rights or licenses, express
 *  or implied, are granted by Apple herein, including but not limited to
 *  any patent rights that may be infringed by your derivative works or by
 *  other works in which the Apple Software may be incorporated.
 *  
 *  The Apple Software is provided by Apple on an "AS IS" basis.  APPLE
 *  MAKES NO WARRANTIES, EXPRESS OR IMPLIED, INCLUDING WITHOUT LIMITATION
 *  THE IMPLIED WARRANTIES OF NON-INFRINGEMENT, MERCHANTABILITY AND FITNESS
 *  FOR A PARTICULAR PURPOSE, REGARDING THE APPLE SOFTWARE OR ITS USE AND
 *  OPERATION ALONE OR IN COMBINATION WITH YOUR PRODUCTS.
 *  
 *  IN NO EVENT SHALL APPLE BE LIABLE FOR ANY SPECIAL, INDIRECT, INCIDENTAL
 *  OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 *  SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 *  INTERRUPTION) ARISING IN ANY WAY OUT OF THE USE, REPRODUCTION,
 *  MODIFICATION AND/OR DISTRIBUTION OF THE APPLE SOFTWARE, HOWEVER CAUSED
 *  AND WHETHER UNDER THEORY OF CONTRACT, TORT (INCLUDING NEGLIGENCE),
 *  STRICT LIABILITY OR OTHERWISE, EVEN IF APPLE HAS BEEN ADVISED OF THE
 *  POSSIBILITY OF SUCH DAMAGE.
 *  
 *  Copyright (C) 2003-2007 Apple, Inc., All Rights Reserved
 */

package org.apache.pdfbox.debugger.ui;

import java.awt.Desktop;
import java.io.File;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;

/**
 * Hooks existing quit and open-file functionality from an existing Java app
 * into handlers for the Mac OS X application menu and Finder open events.
 * Uses {@link java.awt.Desktop} with proxy implementations of
 * {@code java.awt.desktop.QuitHandler} and
 * {@code java.awt.desktop.OpenFilesHandler}. This allows the complete project
 * to be both built and run on any platform without stubs or placeholders.
 */
public final class OSXAdapter
{
    private OSXAdapter()
    {
        // utility class
    }

    // Pass this method an Object and Method equipped to perform application shutdown logic
    // The method passed should return a boolean stating whether the quit should occur
    public static void setQuitHandler(final Object target, final Method quitHandler)
    {
        try
        {
            Desktop desktopObject = Desktop.getDesktop();
            Class<?> quitHandlerClass = Class.forName("java.awt.desktop.QuitHandler");
            final Method setQuitHandlerMethod = desktopObject.getClass().getMethod("setQuitHandler",
                    quitHandlerClass);
            Object osxAdapterProxy = Proxy.newProxyInstance(OSXAdapter.class.getClassLoader(),
                    new Class[]
                    {
                        quitHandlerClass
                    }, new InvocationHandler()
            {
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                {
                    if ("handleQuitRequestWith".equals(method.getName()))
                    {
                        // We just call our own quit handler
                        quitHandler.invoke(target);
                    }
                    return null;
                }
            });
            setQuitHandlerMethod.invoke(desktopObject, osxAdapterProxy);
        }
        catch (Exception ex)
        {
            new ErrorDialog(ex).setVisible(true);
        }
    }

    // Pass this method an Object and a Method equipped to handle document events from the Finder
    // Documents are registered with the Finder via the CFBundleDocumentTypes dictionary in the 
    // application bundle's Info.plist
    public static void setFileHandler(final Object target, final Method fileHandler)
    {
        try
        {
            Desktop desktopObject = Desktop.getDesktop();
            Class<?> filesHandlerClass = Class.forName("java.awt.desktop.OpenFilesHandler");
            Method setOpenFileHandlerMethod = desktopObject.getClass().getMethod("setOpenFileHandler",
                    filesHandlerClass);
            Object osxAdapterProxy = Proxy.newProxyInstance(OSXAdapter.class.getClassLoader(),
                    new Class[]
                    {
                        filesHandlerClass
                    }, new InvocationHandler()
            {
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                {
                    if ("openFiles".equals(method.getName()) && args != null && args.length > 0
                            && args[0] != null)
                    {
                        try
                        {
                            Method getFilesMethod = args[0].getClass().getDeclaredMethod("getFiles",
                                    (Class[]) null);
                            @SuppressWarnings("unchecked")
                            List<File> files = (List<File>) getFilesMethod.invoke(args[0],
                                    (Object[]) null);
                            fileHandler.invoke(target, files.get(0).getAbsolutePath());
                        }
                        catch (Exception ex)
                        {
                            throw new RuntimeException(ex);
                        }
                    }
                    return null;
                }
            });
            setOpenFileHandlerMethod.invoke(desktopObject, osxAdapterProxy);
        }
        catch (Exception ex)
        {
            new ErrorDialog(ex).setVisible(true);
        }
    }
}
