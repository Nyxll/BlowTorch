package com.innovateanyway.btp.settings;

import static org.junit.Assert.assertEquals;

import java.io.StringReader;
import java.util.HashMap;
import java.util.Vector;

import javax.xml.parsers.SAXParserFactory;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;

import android.sax.RootElement;

import com.innovateanyway.btp.alias.AliasData;
import com.innovateanyway.btp.button.SlickButtonData;
import com.innovateanyway.btp.responder.TriggerResponder.FIRE_WHEN;
import com.innovateanyway.btp.responder.ack.AckResponder;
import com.innovateanyway.btp.responder.notification.NotificationResponder;
import com.innovateanyway.btp.responder.script.ScriptResponder;
import com.innovateanyway.btp.responder.toast.ToastResponder;
import com.innovateanyway.btp.speedwalk.DirectionData;
import com.innovateanyway.btp.timer.TimerData;
import com.innovateanyway.btp.trigger.TriggerData;

@RunWith(RobolectricTestRunner.class)
public class HyperSettingsRoundTripTest {

	private HyperSettings roundTrip(HyperSettings in) throws Exception {
		String xml = HyperSettings.writeXml2(in);

		HyperSettings out = new HyperSettings();
		RootElement root = new RootElement("root");
		HyperSAXParser.registerListeners(root, out, new TimerData(), new TriggerData(), new AliasData(), new DirectionData());

		SAXParserFactory spf = SAXParserFactory.newInstance();
		spf.setNamespaceAware(true);
		XMLReader reader = spf.newSAXParser().getXMLReader();
		reader.setContentHandler(root.getContentHandler());
		reader.parse(new InputSource(new StringReader(xml)));

		return out;
	}

	private void assertScalarsEqual(HyperSettings in, HyperSettings out) {
		assertEquals(in.getLineSize(), out.getLineSize());
		assertEquals(in.getLineSpaceExtra(), out.getLineSpaceExtra());
		assertEquals(in.getMaxLines(), out.getMaxLines());
		assertEquals(in.getFontName(), out.getFontName());
		assertEquals(in.getFontPath(), out.getFontPath());
		assertEquals(in.isUseExtractUI(), out.isUseExtractUI());
		assertEquals(in.isAttemptSuggestions(), out.isAttemptSuggestions());
		assertEquals(in.isKeepLast(), out.isKeepLast());
		assertEquals(in.isBackspaceBugFix(), out.isBackspaceBugFix());
		assertEquals(in.isAutoLaunchButtonEdtior(), out.isAutoLaunchButtonEdtior());
		assertEquals(in.isDisableColor(), out.isDisableColor());
		assertEquals(in.getHapticFeedbackMode(), out.getHapticFeedbackMode());
		assertEquals(in.getHapticFeedbackOnPress(), out.getHapticFeedbackOnPress());
		assertEquals(in.getHapticFeedbackOnFlip(), out.getHapticFeedbackOnFlip());
		assertEquals(in.getEncoding(), out.getEncoding());
		assertEquals(in.isKeepScreenOn(), out.isKeepScreenOn());
		assertEquals(in.isFullScreen(), out.isFullScreen());
		assertEquals(in.isRoundButtons(), out.isRoundButtons());
		assertEquals(in.getOrientation(), out.getOrientation());
		assertEquals(in.getBreakAmount(), out.getBreakAmount());
		assertEquals(in.isWordWrap(), out.isWordWrap());
		assertEquals(in.isDebugTelnet(), out.isDebugTelnet());
		assertEquals(in.isRemoveExtraColor(), out.isRemoveExtraColor());
		assertEquals(in.getWrapMode(), out.getWrapMode());
		assertEquals(in.getHyperLinkMode(), out.getHyperLinkMode());
		assertEquals(in.getHyperLinkColor(), out.getHyperLinkColor());
		assertEquals(in.isHyperLinkEnabled(), out.isHyperLinkEnabled());
		assertEquals(in.isSemiIsNewLine(), out.isSemiIsNewLine());
		assertEquals(in.isThrottleBackground(), out.isThrottleBackground());
		assertEquals(in.isProcessPeriod(), out.isProcessPeriod());
		assertEquals(in.isEchoAliasUpdates(), out.isEchoAliasUpdates());
		assertEquals(in.isKeepWifiActive(), out.isKeepWifiActive());
		assertEquals(in.isLocalEcho(), out.isLocalEcho());
		assertEquals(in.isVibrateOnBell(), out.isVibrateOnBell());
		assertEquals(in.isNotifyOnBell(), out.isNotifyOnBell());
		assertEquals(in.isDisplayOnBell(), out.isDisplayOnBell());
		assertEquals(in.getLastSelected(), out.getLastSelected());
	}

	@Test
	public void windowAndServiceScalarsRoundTrip() throws Exception {
		HyperSettings in = new HyperSettings();
		in.setLineSize(22);
		in.setLineSpaceExtra(5);
		in.setMaxLines(500);
		in.setFontName("courier");
		in.setFontPath("/sdcard/font.ttf");
		in.setUseExtractUI(true);
		in.setAttemptSuggestions(true);
		in.setKeepLast(true);
		in.setBackspaceBugFix(true);
		in.setAutoLaunchButtonEdtior(false);
		in.setDisableColor(true);
		in.setHapticFeedbackMode("on");
		in.setHapticFeedbackOnPress("off");
		in.setHapticFeedbackOnFlip("on");
		in.setEncoding("UTF-8");
		in.setKeepScreenOn(false);
		in.setFullScreen(false);
		in.setRoundButtons(false);
		in.setOrientation(1);
		in.setBreakAmount(10);
		in.setWordWrap(false);
		in.setDebugTelnet(true);
		in.setRemoveExtraColor(false);
		in.setWrapMode(HyperSettings.WRAP_MODE.WORD);
		in.setHyperLinkMode(HyperSettings.LINK_MODE.HIGHLIGHT_COLOR);
		in.setHyperLinkColor(0xFF112233);
		in.setHyperLinkEnabled(false);
		in.setSemiIsNewLine(false);
		in.setThrottleBackground(true);
		in.setProcessPeriod(false);
		in.setEchoAliasUpdates(false);
		in.setKeepWifiActive(false);
		in.setLocalEcho(false);
		in.setVibrateOnBell(false);
		in.setNotifyOnBell(true);
		in.setDisplayOnBell(true);
		in.setLastSelected("myset");

		HyperSettings out = roundTrip(in);
		assertScalarsEqual(in, out);
	}

	@Test
	public void aliasesRoundTrip() throws Exception {
		HyperSettings in = new HyperSettings();
		HashMap<String, AliasData> aliases = new HashMap<String, AliasData>();
		AliasData gk = new AliasData();
		gk.setPre("gk");
		gk.setPost("get all kill");
		aliases.put("gk", gk);
		AliasData sc = new AliasData();
		sc.setPre("sc");
		sc.setPost("cast 'shield' self");
		aliases.put("sc", sc);
		in.setAliases(aliases);

		HyperSettings out = roundTrip(in);
		assertScalarsEqual(in, out);
		assertEquals(in.getAliases(), out.getAliases());
	}

	@Test
	public void directionsRoundTrip() throws Exception {
		HyperSettings in = new HyperSettings();
		HashMap<String, DirectionData> directions = new HashMap<String, DirectionData>();
		DirectionData north = new DirectionData();
		north.setDirection("n");
		north.setCommand("north");
		directions.put("n", north);
		DirectionData south = new DirectionData();
		south.setDirection("s");
		south.setCommand("south");
		directions.put("s", south);
		in.setDirections(directions);

		HyperSettings out = roundTrip(in);
		assertScalarsEqual(in, out);
		assertEquals(in.getDirections(), out.getDirections());
	}

	@Test
	public void buttonSetsRoundTrip() throws Exception {
		HyperSettings in = new HyperSettings();

		ColorSetSettings defaultSetInfo = new ColorSetSettings();
		SlickButtonData allDefaultsButton = new SlickButtonData();
		allDefaultsButton.setX(0);
		allDefaultsButton.setY(0);
		Vector<SlickButtonData> defaultButtons = new Vector<SlickButtonData>();
		defaultButtons.add(allDefaultsButton);

		ColorSetSettings customSetInfo = new ColorSetSettings();
		customSetInfo.setPrimaryColor(0xFF010101);
		customSetInfo.setSelectedColor(0xFF020202);
		customSetInfo.setFlipColor(0xFF030303);
		customSetInfo.setLabelColor(0xFF040404);
		customSetInfo.setButtonWidth(60);
		customSetInfo.setButtonHeight(70);
		customSetInfo.setLabelSize(20);
		customSetInfo.setFlipLabelColor(0xFF050505);
		customSetInfo.setLocked(true);
		customSetInfo.setLockNewButtons(false);
		customSetInfo.setLockMoveButtons(true);
		customSetInfo.setLockEditButtons(true);

		// matches its containing set's colors/size exactly -> exercises the colorset-level fallback on read.
		SlickButtonData setMatchedButton = new SlickButtonData();
		setMatchedButton.setX(10);
		setMatchedButton.setY(20);
		setMatchedButton.setPrimaryColor(customSetInfo.getPrimaryColor());
		setMatchedButton.setSelectedColor(customSetInfo.getSelectedColor());
		setMatchedButton.setFlipColor(customSetInfo.getFlipColor());
		setMatchedButton.setLabelColor(customSetInfo.getLabelColor());
		setMatchedButton.setLabelSize(customSetInfo.getLabelSize());
		setMatchedButton.setFlipLabelColor(customSetInfo.getFlipLabelColor());
		setMatchedButton.setWidth(customSetInfo.getButtonWidth());
		setMatchedButton.setHeight(customSetInfo.getButtonHeight());

		SlickButtonData fullyCustomButton = new SlickButtonData();
		fullyCustomButton.setX(30);
		fullyCustomButton.setY(40);
		fullyCustomButton.setLabel("go");
		fullyCustomButton.setText("north");
		fullyCustomButton.setFlipCommand("south");
		fullyCustomButton.setTargetSet("default");
		fullyCustomButton.MOVE_STATE = SlickButtonData.MOVE_NUDGE;
		fullyCustomButton.setWidth(90);
		fullyCustomButton.setHeight(95);
		fullyCustomButton.setPrimaryColor(0xFF0A0A0A);
		fullyCustomButton.setSelectedColor(0xFF0B0B0B);
		fullyCustomButton.setFlipColor(0xFF0C0C0C);
		fullyCustomButton.setLabelColor(0xFF0D0D0D);
		fullyCustomButton.setLabelSize(24);
		fullyCustomButton.setFlipLabel("back");
		fullyCustomButton.setFlipLabelColor(0xFF0E0E0E);

		Vector<SlickButtonData> customButtons = new Vector<SlickButtonData>();
		customButtons.add(setMatchedButton);
		customButtons.add(fullyCustomButton);

		HashMap<String, Vector<SlickButtonData>> buttonSets = new HashMap<String, Vector<SlickButtonData>>();
		buttonSets.put("default", defaultButtons);
		buttonSets.put("custom", customButtons);
		in.setButtonSets(buttonSets);

		HashMap<String, ColorSetSettings> setSettings = new HashMap<String, ColorSetSettings>();
		setSettings.put("default", defaultSetInfo);
		setSettings.put("custom", customSetInfo);
		in.setSetSettings(setSettings);

		HyperSettings out = roundTrip(in);
		assertScalarsEqual(in, out);
		assertEquals(in.getSetSettings(), out.getSetSettings());
		assertEquals(in.getButtonSets(), out.getButtonSets());
	}

	@Test
	public void triggerWithAllResponderTypesRoundTrips() throws Exception {
		HyperSettings in = new HyperSettings();

		TriggerData trigger = new TriggerData();
		trigger.setName("kill trigger");
		trigger.setPattern("^You have slain (.*)\\.$");
		trigger.setInterpretAsRegex(true);
		trigger.setFireOnce(true);
		trigger.setHidden(true);
		trigger.setEnabled(false);

		NotificationResponder notify = new NotificationResponder();
		notify.setTitle("Kill!");
		notify.setMessage("You slew $1");
		notify.setFireType(FIRE_WHEN.WINDOW_CLOSED);
		notify.setUseDefaultSound(true);
		notify.setSoundPath("/sdcard/kill.ogg");
		notify.setUseDefaultLight(true);
		notify.setColorToUse(0xFF00FF00);
		notify.setUseDefaultVibrate(true);
		notify.setVibrateLength(2);
		notify.setSpawnNewNotification(false);
		notify.setUseOnGoingNotification(true);
		trigger.getResponders().add(notify);

		ToastResponder toast = new ToastResponder();
		toast.setMessage("slew $1");
		toast.setDelay(2000);
		toast.setFireType(FIRE_WHEN.WINDOW_OPEN);
		trigger.getResponders().add(toast);

		AckResponder ack = new AckResponder();
		ack.setAckWith("gloat");
		ack.setFireType(FIRE_WHEN.WINDOW_BOTH);
		trigger.getResponders().add(ack);

		ScriptResponder script = new ScriptResponder();
		script.setFunction("onKill");
		script.setFireType(FIRE_WHEN.WINDOW_NEVER);
		trigger.getResponders().add(script);

		HashMap<String, TriggerData> triggers = new HashMap<String, TriggerData>();
		triggers.put(trigger.getName(), trigger);
		in.setTriggers(triggers);

		HyperSettings out = roundTrip(in);
		assertScalarsEqual(in, out);
		assertEquals(in.getTriggers(), out.getTriggers());
	}

	@Test
	public void timerWithRespondersRoundTrips() throws Exception {
		HyperSettings in = new HyperSettings();

		TimerData timer = new TimerData();
		timer.setName("tick");
		timer.setOrdinal(1);
		timer.setSeconds(15);
		timer.setRepeat(false);
		timer.setPlaying(true);

		ToastResponder toast = new ToastResponder();
		toast.setMessage("tick");
		toast.setDelay(500);
		toast.setFireType(FIRE_WHEN.WINDOW_BOTH);
		timer.getResponders().add(toast);

		AckResponder ack = new AckResponder();
		ack.setAckWith("look");
		ack.setFireType(FIRE_WHEN.WINDOW_OPEN);
		timer.getResponders().add(ack);

		HashMap<String, TimerData> timers = new HashMap<String, TimerData>();
		timers.put(timer.getOrdinal().toString(), timer);
		in.setTimers(timers);

		HyperSettings out = roundTrip(in);
		assertScalarsEqual(in, out);
		assertEquals(in.getTimers(), out.getTimers());
	}
}
