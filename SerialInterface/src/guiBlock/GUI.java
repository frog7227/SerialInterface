package guiBlock;
/**
 * @author: Andrew Ostrosky
 * @version 1.0
 * @since 2017-01-24
 */


import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.ArrayList;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;

import commsCommander.IOCommander;
import fileHandling.CSVFileHandling;
import serialconnection.Datapool;
import serialconnection.DiscoverPorts;

@SuppressWarnings("serial")
public class GUI extends JFrame implements ActionListener, ItemListener {
	public static String comPort = "COM1";
	public static int Baud = 115200, aquireMode = 0, pointsAcquired = 0;
	public static double Seconds = 1, sendParameter = 1;
	public static boolean isAcquiring, isConnected, fileChosen;
	public final static ImageIcon IOIOIcon = loadIcon("/icon/IOIOI_mini.png", "IOIOI Icon");
	public static JTextField statusBar;
	public static JTextArea AcquiredData;
	public static String aquiredData = "";

	private static ImageIcon loadIcon(String resourcePath, String description) {
		URL resourceUrl = GUI.class.getResource(resourcePath);
		if (resourceUrl != null) {
			return new ImageIcon(resourceUrl, description);
		}
		return new ImageIcon("icon/IOIOI_mini.png", description);
	}

	public GUI() // Constructor
	{
		super("GDM-8251A Remote Control Console"); // Title Bar
		if (IOIOIcon != null && IOIOIcon.getIconWidth() > 0) {
			setIconImage(IOIOIcon.getImage());
		}
		Container c = getContentPane();
		c.setBackground(Color.WHITE);
		c.setLayout(new BorderLayout());
		// c.add(new JLabel("This Part is useless!", 10));
		statusBar = new JTextField(0); // c.getWidth()-16
		statusBar.setBackground(new Color(245, 241, 222)); // a statusBar of color!
		statusBar.setEditable(false);
		updateStatusBar();
		getContentPane().add(statusBar, java.awt.BorderLayout.PAGE_END);
		AcquiredData = new JTextArea((int) ((600 / 16) - 1), 0); // c.getWidth()-16
		AcquiredData.setBackground(Color.WHITE);
		AcquiredData.setEditable(false);

		JScrollPane ScrollableAcquiredData = new JScrollPane(
				AcquiredData,
				JScrollPane.VERTICAL_SCROLLBAR_ALWAYS,
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		c.add(ScrollableAcquiredData, java.awt.BorderLayout.CENTER);

		// You might just be asking yourself where todo went. I'll never tell you! never!
	}

	//--end of main GUI
	public static void changeRunValue() {
		isAcquiring = !isAcquiring;
		updateStatusBar();
	}

	public static void setRunValue(boolean x) {
		isAcquiring = x;
		updateStatusBar();
	}

	public static void pointCounter(boolean clear) {
		if (!clear) pointsAcquired++;
		else pointsAcquired = 0;
		updateStatusBar();
	}

	public static void AppendText(String Text) {
		if (AcquiredData == null) {
			return;
		}
		Runnable appendTask = new Runnable() {
			@Override
			public void run() {
				AcquiredData.append(Text + "\n");
				AcquiredData.setCaretPosition(AcquiredData.getDocument().getLength());
			}
		};
		if (SwingUtilities.isEventDispatchThread()) {
			appendTask.run();
		} else {
			SwingUtilities.invokeLater(appendTask);
		}
	}

	public static void ClearText() {
		if (AcquiredData == null) {
			return;
		}
		Runnable clearTask = new Runnable() {
			@Override
			public void run() {
				AcquiredData.setText("");
			}
		};
		if (SwingUtilities.isEventDispatchThread()) {
			clearTask.run();
		} else {
			SwingUtilities.invokeLater(clearTask);
		}
	}

	//begin of status bar
	public static void updateStatusBar() {
		if (statusBar == null) {
			return;
		}
		String message = " ";
		//add points if points are used
		if (isAcquiring) message += "Aquiring | ";
		else message += "Not aquiring | ";
		switch (aquireMode) {
		case 0:
			message += "Free Running Aquisition |";
			break;
		case 1:
			message += "Aquiring " + (int) sendParameter + " Points | ";
			break;
		case 2:
			if (sendParameter < 1) message += "Aquiring for " + (Math.round(sendParameter * 60)) + " Seconds | ";
			else if (sendParameter < 60) message += "Aquiring for " + (int) sendParameter + " Minutes | ";
			else message += "Aquiring for " + (Math.round(sendParameter / 60)) + " Hours | ";
			break;
		default:
			message += "Aquisition Mode Error! | ";
			break;
		}
		message += " " + pointsAcquired + " points Acquired";
		final String finalMessage = message;
		Runnable updateTask = new Runnable() {
			@Override
			public void run() {
				statusBar.setText(finalMessage);
			}
		};
		if (SwingUtilities.isEventDispatchThread()) {
			updateTask.run();
		} else {
			SwingUtilities.invokeLater(updateTask);
		}
	}
	//end status bar

	//-- beginning of UART selector method
	public static String chooseUART() {
		ArrayList<String> choices = DiscoverPorts.listPorts();
		if (!choices.isEmpty()) {
			Object[] elMenu = choices.toArray();
			return (String) JOptionPane.showInputDialog(
					null,
					"Choose a COM (UART) port",
					"Select COM Port",
					JOptionPane.QUESTION_MESSAGE,
					IOIOIcon,
					elMenu,
					elMenu[0]); // Initial choice
		} else {
			errorDialog("No Serial ports found!");
			return "noport";
		}
	}
	//-- ending of UART selector method

	private static void resetSerialConnection() {
		if (isAcquiring) {
			IOCommander.SRQData(false, Seconds, 0, 0);
			setRunValue(false);
		}
		if (isConnected || Datapool.isPortOpen()) {
			Datapool.disconnect();
			isConnected = false;
		}
	}

	public static void CreateGUI() throws ClassNotFoundException, InstantiationException, IllegalAccessException, UnsupportedLookAndFeelException {
		JMenuBar menuBar;
		JMenu Filemenu, Baudmenu, Helpmenu, SAmenu, ModeMenu;
		JButton COMPortButton, startStop;
		JMenuItem menuItem;
		JRadioButtonMenuItem rbMenuItem;
		UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
		GUI window = new GUI();

		//Create the menu bar.
		menuBar = new JMenuBar();

		//File Menu
		Filemenu = new JMenu("File");
		Filemenu.setMnemonic(KeyEvent.VK_F);
		Filemenu.getAccessibleContext().setAccessibleDescription("Save, New, etc.");
		menuBar.add(Filemenu);
		// Options within file menu
		menuItem = new JMenuItem("New", KeyEvent.VK_N); //new button with CTRL+N action
		menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK));
		menuItem.getAccessibleContext().setAccessibleDescription("Creates a New file");
		Filemenu.add(menuItem);
		menuItem.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				//System.out.println("Placeholder for New");
				String selectedFile = ChooseNewFile();
				if (selectedFile != null) {
					fileChosen = CSVFileHandling.WriteFile(selectedFile);
				}
			}
		});

		menuItem = new JMenuItem("Save", KeyEvent.VK_S);
		menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK));
		menuItem.getAccessibleContext().setAccessibleDescription("Saves Acquired Data");
		Filemenu.add(menuItem);
		menuItem.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				//System.out.println("Placeholder for Save");
				IOCommander.SRQData(false, Seconds, 0, 0);
				if (fileChosen) {
					CSVFileHandling.SaveCSV();
					ClearText();
				} else {
					errorDialog("No file or changes to Save!");
				}
				fileChosen = false;
			}
		});

		//Mode Menu
		ModeMenu = new JMenu("Mode");
		ModeMenu.setMnemonic(KeyEvent.VK_M);
		ModeMenu.getAccessibleContext().setAccessibleDescription("Adjusts the Aquisition Mode");

		//add radio buttons to mode menu
		ModeMenu.addSeparator();
		ButtonGroup modeChoice = new ButtonGroup();

		JRadioButtonMenuItem freeRunItem = new JRadioButtonMenuItem("Free Run");
		freeRunItem.setSelected(true);
		modeChoice.add(freeRunItem);
		freeRunItem.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				aquireMode = 0;
				updateStatusBar();
			}
		});
		ModeMenu.add(freeRunItem);

		//--

		rbMenuItem = new JRadioButtonMenuItem("Points");
		modeChoice.add(rbMenuItem);
		rbMenuItem.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				String pointsInput = JOptionPane.showInputDialog("Enter the number of points you'd like to aquire");
				if (pointsInput == null || pointsInput.trim().isEmpty()) {
					errorDialog("Invalid Entry");
					aquireMode = 0;
					freeRunItem.setSelected(true);
				} else {
					try {
						double parsed = Double.parseDouble(pointsInput.trim());
						if (parsed <= 0) {
							throw new NumberFormatException("Non-positive value");
						}
						aquireMode = 1;
						sendParameter = parsed;
					} catch (NumberFormatException ex) {
						errorDialog("Invalid Entry");
						aquireMode = 0;
						freeRunItem.setSelected(true);
					}
				}
				updateStatusBar();
			}
		});
		ModeMenu.add(rbMenuItem);

		//--

		rbMenuItem = new JRadioButtonMenuItem("Time");
		modeChoice.add(rbMenuItem);
		rbMenuItem.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				String TimeInput = JOptionPane.showInputDialog("Enter length of time to aquire");
				if (TimeInput == null || TimeInput.trim().isEmpty()) {
					errorDialog("Invalid Entry");
					aquireMode = 0;
					freeRunItem.setSelected(true);
				} else {
					try {
						double parsed = Double.parseDouble(TimeInput.trim());
						if (parsed <= 0) {
							throw new NumberFormatException("Non-positive value");
						}
						aquireMode = 2;
						sendParameter = parsed;
					} catch (NumberFormatException ex) {
						errorDialog("Invalid Entry");
						aquireMode = 0;
						freeRunItem.setSelected(true);
					}
				}
				updateStatusBar();
			}
		});
		ModeMenu.add(rbMenuItem);

		menuBar.add(ModeMenu);

		//Baud rate menu
		Baudmenu = new JMenu("Baud Rate");
		Baudmenu.setMnemonic(KeyEvent.VK_B);
		Baudmenu.getAccessibleContext().setAccessibleDescription("Adjusts Baud Rate for your instrument");

		//add radio buttons to baud rate menu
		Baudmenu.addSeparator();
		ButtonGroup BaudRate = new ButtonGroup();

		int[] baudRates = { 115200, 57600, 38400, 19200, 9600 };
		for (int rate : baudRates) {
			rbMenuItem = new JRadioButtonMenuItem(String.valueOf(rate));
			if (rate == Baud) {
				rbMenuItem.setSelected(true);
			}
			BaudRate.add(rbMenuItem);
			rbMenuItem.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					if (Baud != rate) {
						Baud = rate;
						resetSerialConnection();
					}
				}
			});
			Baudmenu.add(rbMenuItem);
		}
		menuBar.add(Baudmenu);

		//------------------
		SAmenu = new JMenu("Aquire Rate");
		SAmenu.setMnemonic(KeyEvent.VK_R);
		SAmenu.getAccessibleContext().setAccessibleDescription("Adjusts Aquisition Rate from your instrument");

		//add radio buttons to Acquisition rate menu
		SAmenu.addSeparator();
		ButtonGroup SARate = new ButtonGroup();

		rbMenuItem = new JRadioButtonMenuItem("1 Second");
		rbMenuItem.setSelected(true);
		SARate.add(rbMenuItem);
		rbMenuItem.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				Seconds = 1;
			}
		});
		SAmenu.add(rbMenuItem);

		//--

		rbMenuItem = new JRadioButtonMenuItem("500 Milliseconds");
		SARate.add(rbMenuItem);
		rbMenuItem.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				Seconds = 0.5;
			}
		});
		SAmenu.add(rbMenuItem);

		//--
		rbMenuItem = new JRadioButtonMenuItem("250 MilliSeconds");
		SARate.add(rbMenuItem);
		rbMenuItem.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				Seconds = 0.25;
			}
		});
		SAmenu.add(rbMenuItem);

		//--

		rbMenuItem = new JRadioButtonMenuItem("Custom Time");
		SARate.add(rbMenuItem);
		rbMenuItem.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				String SecondsInput = JOptionPane.showInputDialog("Custom time (Seconds)");
				if (SecondsInput == null || SecondsInput.trim().isEmpty()) {
					errorDialog("Invalid Entry");
				} else {
					try {
						double parsed = Double.parseDouble(SecondsInput.trim());
						if (parsed <= 0) {
							throw new NumberFormatException("Non-positive value");
						}
						Seconds = parsed;
					} catch (NumberFormatException ex) {
						errorDialog("Invalid Entry");
					}
				}
			}
		});
		SAmenu.add(rbMenuItem);
		//--

		menuBar.add(SAmenu);

		//------------------

		COMPortButton = new JButton("COM Port");
		COMPortButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				String selected = chooseUART();
				if (selected != null && !"noport".equals(selected)) {
					if (!selected.equals(comPort)) {
						comPort = selected;
						resetSerialConnection();
					}
				}
			}
		});

		menuBar.add(COMPortButton);

		//--

		startStop = new JButton("Start/Stop");
		startStop.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				if (!isConnected || !Datapool.isPortOpen()) {
					try {
						new Datapool().connect(comPort, Baud);
						System.out.println("Successfully connected to " + comPort + " @ " + Baud + " baud");
						isConnected = true;
					} catch (Exception e1) {
						// TODO Auto-generated catch block aka me not gaf
						e1.printStackTrace();
						errorDialog("Unable to connect to the serial port " + comPort);
						isConnected = false;
					}
				}
				if (isConnected && fileChosen) {
					IOCommander.SRQData(!isAcquiring, Seconds, aquireMode, sendParameter);
					System.out.println(sendParameter);
					changeRunValue();
					pointCounter(true);
				} else if (!isConnected) {
					errorDialog("A serial port was never connected to!");
				} else {
					errorDialog("file was not chosen!");
				}
			}
		});

		menuBar.add(startStop);

		//--
		Helpmenu = new JMenu("Help");

		Helpmenu.setMnemonic(KeyEvent.VK_H);
		Helpmenu.getAccessibleContext().setAccessibleDescription("About and Program Help");
		menuBar.add(Helpmenu);
		menuItem = new JMenuItem("About", KeyEvent.VK_A);
		menuItem.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				//System.out.println("Placeholder for About");
				if (Desktop.isDesktopSupported()) {
					try {
						Desktop.getDesktop().browse(new URI("https://github.com/frog7227/SerialInterface")); //Shameless Help
					} catch (IOException e1) {
						// TODO Auto-generated catch block
						e1.printStackTrace();
					} catch (URISyntaxException e1) {
						// TODO Auto-generated catch block WHEN THE URL SYNTAX IS MESSED UP
						e1.printStackTrace();
					}
				}
			}
		});
		menuItem.getAccessibleContext().setAccessibleDescription("Gives Info About this Program");
		Helpmenu.add(menuItem);

		//--

		window.addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent e) {
				resetSerialConnection();
				CSVFileHandling.SaveCSV();
			}
		});

		window.setJMenuBar(menuBar);
		window.setBounds(300, 300, 600, 600);
		window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		window.setVisible(true);
	}

	public static void main(String[] args) {
		SwingUtilities.invokeLater(new Runnable() {
			@Override
			public void run() {
				try {
					CreateGUI();
				} catch (Exception e) {
					System.out.println("For some reason (see below) or another I was unable to Create the GUI!");
					e.printStackTrace();
				}
			}
		});
	}

	public static String ChooseNewFile() {
		JFileChooser fileChooser = new JFileChooser();
		FileNameExtensionFilter filter = new FileNameExtensionFilter("CSV", "csv");
		fileChooser.setFileFilter(filter);
		fileChooser.setApproveButtonText("New");
		int returnVal = fileChooser.showOpenDialog(null);
		if (returnVal == JFileChooser.APPROVE_OPTION) {
			// System.out.println("You chose to open this file: " + fileChooser.getSelectedFile().getAbsolutePath());
			return fileChooser.getSelectedFile().getAbsolutePath();
		}

		return null;
	}

	public static void errorDialog(String Error) {
		if (GraphicsEnvironment.isHeadless()) {
			System.err.println("Error: " + Error);
			return;
		}
		Runnable dialogTask = new Runnable() {
			@Override
			public void run() {
				JOptionPane.showMessageDialog(null, Error, "Error Message", JOptionPane.ERROR_MESSAGE);
			}
		};
		if (SwingUtilities.isEventDispatchThread()) {
			dialogTask.run();
		} else {
			SwingUtilities.invokeLater(dialogTask);
		}
	}

	//these don't even do anything!
	@Override
	public void itemStateChanged(ItemEvent e) {
		// TODO Auto-generated method stub
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		// TODO Auto-generated method (not function, it's SO different...) stub
	}
}