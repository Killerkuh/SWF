/* 
    This file is a part of the SteamWar software.
    
    Copyright (C) 2020  SteamWar.de-Serverteam

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU Affero General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
    GNU Affero General Public License for more details.

    You should have received a copy of the GNU Affero General Public License
    along with this program.  If not, see <https://www.gnu.org/licenses/>.
*/

package de.steamwar.velocitycore.commands;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.steamwar.command.SWCommand;
import de.steamwar.messages.Chatter;
import de.steamwar.sql.SteamwarUser;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class WebpasswordCommand extends SWCommand {

    public WebpasswordCommand() {
        super("webpassword", "webpw", "web");
    }

    private static final HttpClient client = HttpClient.newHttpClient();

    @Register(description = "WEB_USAGE")
    public void genericCommand(Chatter sender) {
        SteamwarUser user = sender.user();

        HttpRequest request = HttpRequest.newBuilder()
                        .POST(HttpRequest.BodyPublishers.noBody())
                        .uri(URI.create("http://localhost:1337/v2/auth/enroll/" + user.getId())).build();

        client.sendAsync(request, responseInfo -> HttpResponse.BodySubscribers.ofString(StandardCharsets.UTF_8)).thenAccept(httpResponse -> {
            JsonObject jsonObject = JsonParser.parseString(httpResponse.body()).getAsJsonObject();

            String token = jsonObject.get("token").getAsString();

            sender.system("WEB_RESET_URL", URLEncoder.encode(token, StandardCharsets.UTF_8));
        });
    }
}
