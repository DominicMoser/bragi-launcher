package com.dmoser.codyssey.bragi.launcher.service;

import com.dmoser.codyssey.bragi.snapcast.api.Api;
import com.dmoser.codyssey.bragi.snapcast.api.Server;

import com.dmoser.codyssey.bragi.snapcast.api.request.server.GetStatus;
import picocli.CommandLine;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;

public class SnapCastProvider {

    private static final URI SERVER_URI;

    static {
        try {
            SERVER_URI = new URI("ws://127.0.0.1:1780/jsonrpc");
        } catch (URISyntaxException e) {
            throw new RuntimeException(e);
        }
    }

    private static Api api = null;

    public static Api api() {
        if(api == null){
            api = new Api(SERVER_URI);
        }
        return api;
    }
}
