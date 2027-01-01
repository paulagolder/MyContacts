package org.lerot.mycontacts.gui;

import org.lerot.mycontacts.gui.widgets.jswDropDownContactBox;
import org.lerot.mycontacts.*;
import org.lerot.mywidgets.*;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.util.*;
import java.util.Map.Entry;

import static org.lerot.mycontacts.MyContacts.panelstyles;

public class editPanel extends jswVerticalPanel implements ActionListener
{

    private static final long serialVersionUID = 1L;
    private static final int YES = 0;
    private static jswStyles tagtablestyles;
    private static jswStyles arraytablestyles;
    private static jswStyles tablestyles;
    private static jswStyles linktablestyles;
    private final jswTextBox[] attfieldeditbox = new jswTextBox[10];
    private jswCheckbox[] tagcheckbox = new jswCheckbox[0];
    private final Color background = Color.decode(jswTheme.EDITAREA);
    boolean addselector = false;
    private jswTextBox atteditbox;
    private mcAttribute edattribute;
    private String edit = "";
    private String editattributekey;
    private jswDropDownBox newlabel;
    private ArrayList<String> newtypekeys = new ArrayList<String>();
    private ArrayList<String> newtypelabels = new ArrayList<String>();
    private jswDropDownContactBox parentselect;
    private jswTextBox tideditbox;
    private jswLabel tagspanel;
    private jswTextBox newtagpanel;
    private String vcarddirectory;
    private jswTextBox atype;
    private String edattributename;
    private jswDropDownBox linkselect;
    private int selectedtag=-1;

    public editPanel()
    {
        super("edit", false, false);
        vcarddirectory = MyContacts.topgui.desktop;
        tagtablestyles = makeTagTableStyles();
        //  tablestyles = makeTableStyles();
        tablestyles = searchTableStyles();
        arraytablestyles = makeArrayTableStyles();
        linktablestyles = makeLinkTableStyles();
    }

    public static jswStyles searchTableStyles()
    {
        jswStyles tablestyles = new jswStyles();
        tablestyles.name = "defaulttable";
        jswStyle tablestyle = tablestyles.makeStyle("table");
        tablestyle.putAttribute("borderwidth", "1");
        tablestyle.putAttribute("borderColor", jswTheme.BORDER);
        jswStyle cellstyle = tablestyles.makeStyle("cell");
        cellstyle.putAttribute("fontSize", jswTheme.TEXT);
        cellstyle.putAttribute("fontStyle", Font.PLAIN);
        cellstyle.putAttribute("borderColor", jswTheme.CELLBORDER);
        cellstyle.putAttribute("borderWidth", 1);
        cellstyle.putAttribute("padding", 4);
        jswStyle rowstyle = tablestyles.makeStyle("row");
        rowstyle.putAttribute("minheight", 50);
        jswStyle cell00style = tablestyles.makeStyle("cell");
        //cell00style.putAttribute("foregroundColor", "transparent");
        cell00style.putAttribute("minheight", 50);
        jswStyle colstyle = tablestyles.makeStyle("col");
        colstyle.setHorizontalAlign("RIGHT");
        jswStyle col0style = tablestyles.makeStyle("col_0");
        col0style.putAttribute("fontStyle", Font.BOLD);
        col0style.putAttribute("fontSize", jswTheme.TEXT);
        col0style.putAttribute("minwidth", true);
        col0style.setHorizontalAlign("LEFT");
        jswStyle col1style = tablestyles.makeStyle("col_1");
        col1style.putAttribute("width", 100);
        jswStyle col2style = tablestyles.makeStyle("col_2");
        jswStyle col3style = tablestyles.makeStyle("col_3");
        col3style.putAttribute("minwidth", true);
        return tablestyles;
    }

    @Override
    public void actionPerformed(ActionEvent evt)
    {
        mcContact selcontact = MyContacts.selbox.getSelcontact();
        // the detail being edited, looked up on the contact shown now: after
        // moving to another contact, the one remembered from when Edit was
        // pressed belongs to the previous contact
        if (selcontact != null && editattributekey != null && !editattributekey.isEmpty())
            edattribute = selcontact.getAttributebyKey(editattributekey);
        String cmd = evt.getActionCommand();
        System.out.println(" action ep: " + cmd);
       // HashMap<String, String> cmdmap = jswUtils.parsecsvstring(cmd);
       // String action = cmdmap.get("command");
        String action= cmd;
        if (action != null && !action.isEmpty())
        {
            action = action.toUpperCase();
            if(action.startsWith("TAG:"))
            {
                int tagno = Integer.parseInt(action.substring(4));
                selectedtag=tagno;
            }
            else if (action.equals("IMPORTVCARD"))
            {
                mcImportContact imcontact = importVcard();
                if (imcontact != null)
                {
                    String imtid = imcontact.getAttributeValue("tid");
                    int n = JOptionPane.showConfirmDialog(this, "Do you want to import this Vcard " + imtid, "Accept Import?", JOptionPane.YES_NO_OPTION);
                    // System.out.println("reply =" + n);
                    if (n == YES)
                    {
                        selcontact.updateFromVcardImport(imcontact);
                    }
                }

            } else if (action.equalsIgnoreCase("COMBOBOXCHANGED"))
            {
                String value= "help";
               // String value = cmdmap.get("value");
                linkselect.removeActionListener(this);
                linkselect.setSelected(value);
                linkselect.addActionListener(this,"changebox");
            } else if (action.startsWith("IMPORT"))
            {
                JTextArea textArea = new JTextArea(6, 25);
                textArea.setText("");
                textArea.setEditable(true);
                int result = JOptionPane.showConfirmDialog(this, textArea, "Text Box and Text Area Example", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                if (result == 0)
                {
                    String imaddr = textArea.getText();
                    Map<String, String> addmap = mcAddressDataType.parse(imaddr);
                    String addarray = mcUtilities.keyvaluesmaptoArrayString(addmap, "=");
                    edattribute.getAttributevalue().setValue(addarray, "now");
                    edattribute.dbupdateAttribute();
                    edit = "";
                    System.out.println("    update  " + editattributekey);
                    System.out.println("    update to.. " + imaddr);
                }
            } else if (action.startsWith("VIEW:"))
            {
                String vstr = action.substring(5);
                selcontact = MyContacts.selbox.FindbyID(vstr);
                // the drop-down at the top follows
                MyContacts.selbox.showContact(selcontact);
                edit = "";
                MyContacts.topgui.refreshView();
            } else if (action.startsWith("DISCONNECT:"))
            {
                String vstr = action.substring(11);
                selcontact.deleteAttributebyKey(vstr);
                System.out.println("removing " + vstr + " from " + selcontact);
            } else if (action.equals("ADDLINK"))
            {
                mcContact linkcontact = parentselect.getSelectedValue();
                if (linkcontact == null)
                {
                    JOptionPane.showMessageDialog(this, "Choose the group, family or person first.");
                    return;
                }
                String linktype = linkselect.getSelectedValue();
                System.out.println("adding " + selcontact + " as " + linktype + " : " + linkcontact);
                // member links are keyed by the linked contact's id; a related
                // link by the relationship, typed in the box or asked for here
                String qualifier = linkcontact.getIDstr();
                if (linktype.equalsIgnoreCase("related"))
                {
                    qualifier = askRelationship(atteditbox.getText(), selcontact, linkcontact);
                    if (qualifier == null) return;
                }
                mcAttribute newatt = selcontact.createAttribute(linktype, qualifier, false);
                if (newatt != null)
                {
                    newatt.getAttributevalue().setValue(linkcontact.getIDstr(), "now");
                    System.out.println("newlink:" + newatt);
                    newatt.dbupsertAttribute();
                } else System.out.println(" cannot create duplicate");
            } else if (action.startsWith("REFLECT:"))
            {
                // REFLECT:<cid of the other contact>:<root of its link>:<qualifier of its link>
                System.out.println(" reflect=" + action);
                String[] data = action.substring(8).toLowerCase().split(":", 3);
                String newid = mcUtilities.makeIDstr(data[0]);
                String root = mcContact.reflectRoot(data[1]);
                String qualifier = newid;
                if (root.equals("related"))
                {
                    // a girlfriend link is offered back as has_girlfriend, for the
                    // user to change to boyfriend; has_girlfriend offers girlfriend
                    String theirqualifier = data.length > 2 ? data[2] : "";
                    String offer = "";
                    if (theirqualifier.startsWith("has_")) offer = theirqualifier.substring(4);
                    else if (!theirqualifier.isEmpty() && !theirqualifier.matches("\\d+"))
                        offer = "has_" + theirqualifier;
                    qualifier = askRelationship(offer, selcontact, MyContacts.selbox.FindbyID(newid));
                    if (qualifier == null) return;
                }
                System.out.println("adding link to " + newid + " " + root + " " + qualifier);
                mcAttribute newatt = selcontact.createAttribute(root, qualifier);
                if (newatt != null)
                {
                    newatt.getAttributevalue().setValue(newid, "now");
                    System.out.println("new attribute:" + newatt);
                    newatt.dbupsertAttribute();
                } else
                {
                    JOptionPane.showMessageDialog(this, "This contact already has a " + root + " link called " + qualifier + ".\nEdit that one first, then reflect again.");
                }
            } else if (action.startsWith("ADDTOGROUP"))
            {
                mcContact parent = parentselect.getSelectedValue();
                System.out.println("adding " + selcontact + " to " + parent);
            } else if (action.equals("CANCEL"))
            {
                edit = "";
            } else if (action.equals("EDITID"))
            {
                edit = "editid";
            } else if (action.startsWith("REMOVELINK:"))
            {
                removeLink(selcontact, selcontact.getAttributebyKey(action.substring(11).toLowerCase()));
            } else if (action.startsWith("EDITATTRIBUTE:"))
            {
                edit = "editattribute";
                editattributekey = action.substring(14).toLowerCase();
                edattribute = selcontact.getAttributebyKey(editattributekey);
                if (edattribute == null) return;
            } else if (action.startsWith("REPLACE"))
            {
                // a picture, shrunk to photo size, saved straight away;
                // cancelling leaves the photo as it was
                JFileChooser chooser = new JFileChooser(System.getProperty("user.home") + "/Pictures");
                chooser.setFileFilter(new FileNameExtensionFilter("Pictures", "jpg", "jpeg", "png", "gif", "bmp"));
                if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
                File file = chooser.getSelectedFile();
                String newattributevalue;
                try
                {
                    newattributevalue = mcImageDataType.photoFromFile(file);
                } catch (IOException e)
                {
                    newattributevalue = null;
                }
                if (newattributevalue == null)
                {
                    JOptionPane.showMessageDialog(this, "Cannot read " + file.getName() + " as a picture.",
                            "Photo", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                mcAttribute photo = selcontact.updateAttributebyKey(editattributekey, newattributevalue);
                mcDataObject.current().transaction(photo::dbupsertAttribute);
                System.out.println(" updated image " + editattributekey + " for " + selcontact);
                edit = "";
            } else if (action.equalsIgnoreCase("UPDATEID"))
            {
                String newcontacttid = tideditbox.getText();
                selcontact.updateContactTID(newcontacttid);
                MyContacts.selbox.refreshAll();
                MyContacts.topgui.getContentPane().validate();
                edit = "";
            } else if (action.equalsIgnoreCase("UPDATELINKTOATTRIBUTE"))
            {
                String newattributequalifier = atteditbox.getText();
                edattribute.updateQualifier(newattributequalifier);
                edit = "";
                System.out.println("    update  " + editattributekey + " update to.. " + newattributequalifier);
            } else if (action.equals("UPDATEATTRIBUTE"))
            {
                String newattributevalue = atteditbox.getText();
                String newattributequalifier = atype.getText().trim();
                if (qualifierTaken(selcontact, newattributequalifier)) return;
                edattribute.getAttributevalue().setValue(newattributevalue, "now");
                edattribute.dbupdateAttribute(newattributequalifier);
                edit = "";
                // System.out.println(" attribute "+edattribute.getRoot()+"
                // update to.. " + newattributevalue);
            } else if (action.equalsIgnoreCase("UPDATEARRAYATTRIBUTE"))
            {
                Map<String, String> valuelist = new LinkedHashMap<String, String>();
                for (jswTextBox abox : attfieldeditbox)
                {
                    if (abox == null) break;
                    valuelist.put(abox.getTag(), abox.getText().trim());
                }
                if (edattribute.isType("date") && !validDate(valuelist)) return;
                String newattributequalifier = atype.getText().trim();
                if (qualifierTaken(selcontact, newattributequalifier)) return;
                edattribute.getAttributevalue().setValue(valuelist, "now");
                edattribute.dbupdateAttribute(newattributequalifier);
                if (edattribute.getRoot().equals("name"))
                {
                    if (selcontact.getTID().equals("new contact"))
                    {
                        String newtid = edattribute.getFormattedValue();
                        mcAttribute tidattribute = selcontact.updateAttribute("tid", "", newtid);
                        tidattribute.dbupdateAttribute();
                        selcontact.setTID(newtid);
                    }
                }
                edit = "";
            } else if (action.equalsIgnoreCase("DELETECONTACT"))
            {
                int n = JOptionPane.showConfirmDialog(this, "Do you want to delete this contact?", "DELETE CONTACT?", JOptionPane.YES_NO_OPTION);
                // System.out.println("reply =" + n);
                if (n == YES)
                {
                    // then on to the next contact in the browse list (the
                    // first, if this was the last)
                    mcContact gone = MyContacts.selbox.getSelcontact();
                    Vector<mcContact> browsing = MyContacts.selbox.getBrowsecontactlist().makeOrderedContactsVector();
                    int at = browsing.indexOf(gone);
                    mcContact next = at >= 0 && at + 1 < browsing.size() ? browsing.get(at + 1)
                            : browsing.isEmpty() || browsing.get(0) == gone ? null : browsing.get(0);
                    gone.deleteContact();
                    MyContacts.selbox.setSelcontact(next);
                    MyContacts.selbox.update();
                    edit = "";
                    MyContacts.topgui.refreshView();
                } else
                    edit = "editid";
            } else if (action.equalsIgnoreCase("DELETETAGS"))
            {
                Set<String> ataglist = new HashSet<String>();
                int k = 0;
                for (jswCheckbox atag : tagcheckbox)
                {
                    if (atag != null)
                    {
                        String tag = atag.getTag();

                        if (atag.isSelected())
                        {
                            System.out.println(" TAG " + tag);
                            ataglist.add(tag);
                            k++;
                        }
                    }
                }
                int n = JOptionPane.showConfirmDialog(this, "Do you want to delete these " + k + " Tags?", "DELETE TAGS?", JOptionPane.YES_NO_OPTION);
                // System.out.println("reply =" + n);
                if (n == YES)
                {
                    edattribute.getAttributevalue().deleteTags(ataglist);
                    edattribute.dbupdateAttribute();
                    edit = "";
                }
                edit = "editattribute";

            } else if (action.equalsIgnoreCase("INSERTTAG"))
            {
                Set<String> ataglist = new HashSet<String>();
                // jswTextBox atag = newtagpanel;
                String newtagvalue = newtagpanel.getText().trim();
                edit = "editattribute";
                if (newtagvalue.length() < 2)
                {
                    JOptionPane.showMessageDialog(this, "Type the new tag (at least two letters) first.");
                } else if (edattribute.getTags().contains(newtagvalue))
                {
                    JOptionPane.showMessageDialog(this, "This contact already has the tag " + newtagvalue + ".");
                } else
                {
                    ataglist.add(newtagvalue);
                    edattribute.getAttributevalue().insertTagValues(ataglist);
                    edattribute.dbupdateAttribute();
                }
            } else if (action.equalsIgnoreCase("DELETEATTRIBUTE"))
            {
                int n = JOptionPane.showConfirmDialog(this, "Do you want to delete this attribute?", "DELETE ATTRIBUTE?", JOptionPane.YES_NO_OPTION);
                if (n == YES)
                {
                    selcontact.removeAttributebyKey(edattribute.getKey());
                    edattribute.dbdeleteAttribute();
                    edit = "";
                }

            } else if (action.equalsIgnoreCase("CREATE NEW ATTRIBUTE"))
            {
                // the list shows labels; the detail is made with the type's key
                int chosen = newtypelabels.indexOf(newlabel.getSelectedValue());
                if (chosen < 0) return;
                mcAttribute newatt = selcontact.createAttribute(newtypekeys.get(chosen), "");
                newatt.dbinsertAttribute();
            } else System.out.println("ep action1 " + action + " unrecognised ");
        } else
        {
            System.out.println("ep action1 " + " is null ");
            System.out.println(evt.getSource().toString());
        }
        makeEditPanel();
    }

    // take a link off this contact, after asking; the other contact keeps
    // any link it has back, which then shows under "not yet reflected"
    private void removeLink(mcContact selcontact, mcAttribute link)
    {
        if (link == null) return;
        String list = switch (link.getRoot())
        {
            case "hasmember" -> "Has Members";
            case "memberof" -> "Member Of";
            default -> "Related to";
        };
        int answer = JOptionPane.showConfirmDialog(this, "Remove " + link.getTag() + " from " + list + "?",
                "Remove link", JOptionPane.OK_CANCEL_OPTION);
        if (answer != JOptionPane.OK_OPTION) return;
        if (!MyContacts.dbTransaction("Removing the link", link::dbdeleteAttribute)) return;
        selcontact.removeAttributebyKey(link.getKey());
        edit = "";
    }

    // an attribute's value for the screen; an empty one (stored as "null",
    // e.g. a detail of a new contact still to fill in) shows blank
    private static String shown(mcAttribute attribute)
    {
        String value = attribute.getFormattedValue();
        return value == null || value.equals("null") ? "" : value;
    }

    public void clearEdit()
    {
        edit = "";
        editattributekey = "";
    }

    private mcImportContact importVcard()
    {
        String fname = vcarddirectory;
        File vfile = new File(fname);
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Select Vcard");
        FileNameExtensionFilter filter = new FileNameExtensionFilter("vcf", "vcf");
        fc.setFileFilter(filter);
        fc.setSelectedFile(vfile);
        int returnVal = fc.showOpenDialog(this);

        if (returnVal == JFileChooser.APPROVE_OPTION)
        {
            // String vout = selcontact.toVcard();
            File fileToLoad = fc.getSelectedFile();
            String filepath = fileToLoad.getPath();

            try
            {
                mcImportContact nextcontact = null;
                vcarddirectory = fileToLoad.getParentFile().getCanonicalPath();
                mcMappings mappings = MyContacts.topgui.currentcon.createMappings("import", "Vcard");
                vcardContactReader cr = new vcardContactReader(filepath, mappings);
                if (cr != null)
                {
                    try
                    {
                        nextcontact = cr.getContact();
                        System.out.println(" Loading.... " + nextcontact);
                    } catch (mcGetContactException e)
                    {
                        System.out.println(" exception... " + cr.getExceptions().size());
                    }
                }
                System.out.println(" returniung.with exceptions  " + cr.getExceptions().size());
                return nextcontact;

            } catch (UnsupportedEncodingException e)
            {
                // TODO Auto-generated catch block
                e.printStackTrace();
            } catch (FileNotFoundException e)
            {
                // TODO Auto-generated catch block
                e.printStackTrace();
            } catch (IOException e)
            {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }

        }
        return null;
    }

    private jswStyles makeArrayTableStyles()
    {
        jswStyles tablestyles = jswStyles.clone("ArrayTableStyles", MyContacts.getTableStyles());
        jswStyle cellstyle = tablestyles.makeStyle("cell");
        cellstyle.putAttribute("foregroundColor", "BLACK");
        cellstyle.putAttribute("borderWidth", "1");
        cellstyle.putAttribute("borderColor", jswTheme.CELLBORDER);
        cellstyle.setHorizontalAlign("LEFT");
        cellstyle.putAttribute("fontsize", jswTheme.TEXT);

        jswStyle cellcstyle = tablestyles.makeStyle("xcellcontent");
        // cellcstyle.putAttribute("backgroundColor", "transparent");
        cellcstyle.putAttribute("foregroundColor", "Red");
        cellcstyle.setHorizontalAlign("LEFT");
        cellcstyle.putAttribute("fontsize", jswTheme.TEXT);

        jswStyle col0style = tablestyles.makeStyle("col_0");
        col0style.putAttribute("fontStyle", Font.BOLD);
        col0style.setHorizontalAlign("RIGHT");
        col0style.putAttribute("minwidth", "true");

        jswStyle col1style = tablestyles.makeStyle("col_1");
        col1style.putAttribute("fontStyle", Font.BOLD);
        col1style.setHorizontalAlign("RIGHT");

        jswStyle tablestyle = tablestyles.makeStyle("table");
        tablestyle.putAttribute("foregroundColor", "Green");
        tablestyle.putAttribute("borderWidth", "2");
        tablestyle.putAttribute("borderColor", jswTheme.BORDER);

        return tablestyles;
    }

    // asks what a related contact is to this one, starting from offer;
    // null if the user cancels or leaves it empty
    private String askRelationship(String offer, mcContact selcontact, mcContact linkcontact)
    {
        String name = linkcontact == null ? "this contact" : linkcontact.getName();
        String answer = (String) JOptionPane.showInputDialog(this,
                "How is " + name + " related to " + selcontact.getName() + "?\n(girlfriend, brother, ...)",
                "Relationship", JOptionPane.QUESTION_MESSAGE, null, null, offer == null ? "" : offer.trim());
        if (answer == null || answer.trim().isEmpty()) return null;
        return answer.trim().toLowerCase();
    }

    // links other contacts hold to this one with none back; explanation says
    // what that means and what REFLECT will do
    private jswVerticalPanel makeLinkedFromPanel(mcAttributes getlinked, String selector, String title, String explanation)
    {
        jswVerticalPanel frame = new jswVerticalPanel("title", false, false);
        jswLabel memberheading = new jswLabel(title);
        frame.add(memberheading);
        jswLabel explanationlabel = new jswLabel(explanation);
        explanationlabel.setStyleAttribute("fontStyle", Font.ITALIC);
        explanationlabel.applyStyle();
        frame.add(explanationlabel);
        jswTable memberpanel = new jswTable(this, selector, linktablestyles);

        int row = 0;
        for (Entry<String, mcAttribute> anentry : getlinked.entrySet())
        {
            mcAttribute anattribute = anentry.getValue();
            String aqualifier = anattribute.getQualifier();
            int cid = anattribute.getCid();
            mcContact linkedcontact = MyContacts.selbox.FindbyID(cid);
            if (linkedcontact != null)
            {
                jswLabel alabel = new jswLabel(linkedcontact.getName());
                memberpanel.addCell(alabel, row, 0);
                // a member link's qualifier is only the contact's id
                jswLabel aqual = new jswLabel(selector.equals("related") ? aqualifier : "");
                memberpanel.addCell(aqual, row, 1);
                jswHorizontalPanel buttonpanel = new jswHorizontalPanel();
                jswButton viewcontact = new jswButton(this, "VIEW", "VIEW:" + linkedcontact.getIDstr());
                buttonpanel.add(viewcontact);
                jswButton disconnect = new jswButton(this, "REFLECT", "REFLECT:" + cid + ":" + selector + ":" + aqualifier);
                disconnect.setToolTipText("Add the matching link back to " + linkedcontact.getName());
                buttonpanel.add(disconnect);
                memberpanel.addCell(buttonpanel, row, 2);
            } else
            {
                jswLabel alabel = new jswLabel(" invalid link ");
                memberpanel.addCell(alabel, row, 0);
                jswLabel aqual = new jswLabel(anattribute.getQualifier());
                memberpanel.addCell(aqual, row, 1);
                jswHorizontalPanel buttonpanel = new jswHorizontalPanel();
                jswButton disconnect = new jswButton(this, "DELETE", "DELETE" + anattribute.getKey());
                buttonpanel.add(disconnect);
                memberpanel.addCell(buttonpanel, row, 2);
            }
            row++;

        }
        if (row == 0)
        {
            return null;
        } else
        {
            frame.add(memberpanel);
            return frame;
        }

    }


    private jswStyles makeLinkTableStyles()
    {
        jswStyles tablestyles = jswStyles.clone("ArrayTableStyles", MyContacts.getTableStyles());
        jswStyle cellstyle = tablestyles.makeStyle("cell");
        cellstyle.putAttribute("foregroundColor", jswTheme.ACCENT);
        cellstyle.putAttribute("borderWidth", "1");
        cellstyle.putAttribute("borderColor", jswTheme.CELLBORDER);
        cellstyle.setHorizontalAlign("LEFT");
        cellstyle.putAttribute("fontsize", jswTheme.TEXT);

        jswStyle hpstyle = tablestyles.makeStyle("xjswHorizontalPanel");
        hpstyle.putAttribute("foregroundColor", "Green");
        hpstyle.putAttribute("borderWidth", "2");
        hpstyle.putAttribute("borderColor", "gray");
        hpstyle.putAttribute("cellBorderColor", jswTheme.CELLBORDER);
        hpstyle.putAttribute("cellBorderWidth", "10");

        jswStyle bpstyle = tablestyles.makeStyle("buttonpanel");
        bpstyle.putAttribute("foregroundColor", "Green");
        bpstyle.putAttribute("borderWidth", "2");
        bpstyle.putAttribute("borderColor", jswTheme.BORDER);

        jswStyle col0style = tablestyles.makeStyle("col_0");
        col0style.putAttribute("fontStyle", Font.BOLD);
        col0style.setHorizontalAlign("RIGHT");
        col0style.putAttribute("minwidth", "true");

        jswStyle col1style = tablestyles.makeStyle("col_1");
        col1style.putAttribute("fontStyle", Font.BOLD);
        col1style.setHorizontalAlign("LEFT");

        jswStyle col2style = tablestyles.makeStyle("col_2");
        col2style.putAttribute("horizontalAlignment", "RIGHT");
        col2style.putAttribute("minwidth", "true");

        return tablestyles;
    }

 /*   private jswVerticalPanel xmakeLinkToPanel(mcContact selcontact, String selector, String title)
    {
        jswVerticalPanel frame = new jswVerticalPanel("LinkTo", false, false);
        jswLabel memberheading = new jswLabel(title);
        frame.add(memberheading);
        jswTable memberpanel = new jswTable(this, selector, linktablestyles);

        if (selcontact != null)
        {
            Map<String, mcAttribute> attributes = selcontact.getAttributesbyRoot(selector);
            if (attributes.size() < 1)
            {
                return null;
            }

            int row = 0;

            for (Entry<String, mcAttribute> anentry : attributes.entrySet())
            {
                mcAttribute anattribute = anentry.getValue();
                // mcAttributeType attype = anentry.getValue();
                // if (anattribute.getDisplaygroup().contains("E"))
                if (anattribute.getRoot().equalsIgnoreCase(selector))
                {
                    String value = anattribute.getValue();
                    String qualifier = anattribute.getQualifier();
                    String attributekey = anattribute.getKey();
                    mcContact linkedcontact = MyContacts.selbox.FindbyID(qualifier);

                    if (linkedcontact != null)
                    {
                        if (editattributekey.equalsIgnoreCase(attributekey))
                        {
                            jswLabel alabel = new jswLabel(linkedcontact.getName());
                            memberpanel.addCell(alabel, row, 0);
                            jswLabel aqlabel = new jswLabel(qualifier);
                            memberpanel.addCell(aqlabel, row, 1);
                            atteditbox = new jswTextBox(this, "qualifier", 100);
                            atteditbox.setText(qualifier);
                            atteditbox.setEnabled(true);
                            memberpanel.addCell(atteditbox, " FILLW ", row, 1);
                            atteditbox.setStyleAttribute("myheight", 50);
                            atteditbox.applyStyle();
                            jswHorizontalPanel buttonpanel = new jswHorizontalPanel();
                            jswButton viewcontact2 = new jswButton(this, "UPDATE", "UPDATELINKTOATTRIBUTE");
                            buttonpanel.add(viewcontact2);
                            jswButton viewcontact3 = new jswButton(this, "DELETE", "DELETEATTRIBUTE");
                            buttonpanel.add(viewcontact3);
                            memberpanel.addCell(buttonpanel, row, 2);
                        } else
                        {
                            jswLabel alabel = new jswLabel(linkedcontact.getName());
                            //   jswLabel alabel = new jswLabel(value);
                            memberpanel.addCell(alabel, row, 0);
                            jswLabel aqlabel = new jswLabel(qualifier);
                            memberpanel.addCell(aqlabel, row, 1);
                            jswHorizontalPanel buttonpanel = new jswHorizontalPanel();
                            jswButton viewcontact2 = new jswButton(this, "VIEW", "VIEW:" + linkedcontact.getIDstr());
                            buttonpanel.add(viewcontact2);
                            jswButton disconnect = new jswButton(this, "Edit", "EDITATTRIBUTE:" + anattribute.getKey());
                            buttonpanel.add(disconnect);
                            memberpanel.addCell(buttonpanel, row, 2);
                        }
                    } else
                    {
                        jswLabel alabel = new jswLabel(value);
                        memberpanel.addCell(alabel, row, 0);
                        alabel = new jswLabel(qualifier + " (not found linked contact )");
                        memberpanel.addCell(alabel, row, 1);
                        jswHorizontalPanel buttonpanel = new jswHorizontalPanel();
                        jswButton disconnect = new jswButton(this, "DISCONNECT", "DISCONNECT:" + anattribute.getKey());
                        buttonpanel.add(disconnect);
                        memberpanel.addCell(buttonpanel, row, 2);
                        buttonpanel.applyStyle(linktablestyles.getStyle("buttonpanel"));
                    }
                    row++;
                }
            }
            if (row == 0)
            {
                return null;
            } else frame.add(memberpanel);
            return frame;
        } else
        {
            return null;
        }

    }*/

    private jswVerticalPanel makeLinkToPanel(mcAttributes attributes, String selector, String title)
    {
        jswVerticalPanel frame = new jswVerticalPanel("LinkTo", false, false);
        jswLabel memberheading = new jswLabel(title);
        frame.add(memberheading);
        jswTable memberpanel = new jswTable(this, selector, linktablestyles);

        int row = 0;
        for (Entry<String, mcAttribute> anentry : attributes.entrySet())
        {
            mcAttribute anattribute = anentry.getValue();
            String value = anattribute.getValue();
            String qualifier = anattribute.getQualifier();
            String attributekey = anattribute.getKey();
            String tid = anattribute.getTag();

            if (editattributekey.equalsIgnoreCase(attributekey))
            {
                jswLabel alabel = new jswLabel(tid);
                memberpanel.addCell(alabel, row, 0);
                jswLabel aqlabel = new jswLabel(qualifier);
                memberpanel.addCell(aqlabel, row, 1);
                atteditbox = new jswTextBox(this, "qualifier", 100,"");
                atteditbox.setText(qualifier);
                atteditbox.setEnabled(true);
                memberpanel.addCell(atteditbox, " FILLW ", row, 1);
                atteditbox.setStyleAttribute("myheight", 50);
                atteditbox.applyStyle();
                jswHorizontalPanel buttonpanel = new jswHorizontalPanel();
                jswButton viewcontact2 = new jswButton(this, "UPDATE", "UPDATELINKTOATTRIBUTE");
                buttonpanel.add(viewcontact2);
                jswButton viewcontact3 = new jswButton(this, "DELETE", "DELETEATTRIBUTE");
                buttonpanel.add(viewcontact3);
                memberpanel.addCell(buttonpanel, row, 2);
            } else
            {
                jswLabel alabel = new jswLabel(tid);
                //   jswLabel alabel = new jswLabel(value);
                memberpanel.addCell(alabel, row, 0);
                // a member link's qualifier is only the contact's id
                jswLabel aqlabel = new jswLabel(selector.equals("related") ? qualifier : "");
                memberpanel.addCell(aqlabel, row, 1);
                jswHorizontalPanel buttonpanel = new jswHorizontalPanel();

                jswButton viewcontact2 = new jswButton(this, "VIEW", "VIEW:" + value);
                buttonpanel.add(viewcontact2);
                // a related link's relationship can be changed; a member link
                // holds only the other contact's id, so has nothing to edit
                if (selector.equals("related"))
                {
                    jswButton disconnect = new jswButton(this, "Edit", "EDITATTRIBUTE:" + anattribute.getKey());
                    buttonpanel.add(disconnect);
                }
                jswButton remove = new jswButton(this, "Remove", "REMOVELINK:" + anattribute.getKey());
                remove.setToolTipText("Remove " + tid + " from " + title);
                buttonpanel.add(remove);
                memberpanel.addCell(buttonpanel, row, 2);
            }
            row++;
        } frame.add(memberpanel);
        return frame;
    }

    private jswStyles makeTableStyles()
    {
        jswStyles tablestyles = jswStyles.clone("TableStyles", MyContacts.getTableStyles());

        jswStyle tablestyle = tablestyles.makeStyle("table");
        tablestyle.putAttribute("foregroundColor", "Green");
        tablestyle.putAttribute("borderWidth", "2");
        tablestyle.putAttribute("borderColor", jswTheme.BORDER);

        jswStyle jtablestyle = tablestyles.makeStyle("jswtable");
        jtablestyle.putAttribute("borderWidth", "2");
        jtablestyle.putAttribute("borderColor", jswTheme.BORDER);

        jswStyle bpstyle = tablestyles.makeStyle("buttonpanel");
        bpstyle.putAttribute("borderWidth", "2");
        bpstyle.putAttribute("borderColor", jswTheme.BORDER);

        jswStyle cellstyle = tablestyles.makeStyle("cell");
        cellstyle.setHorizontalAlign("LEFT");

        jswStyle cellcstyle = tablestyles.makeStyle("xcellcontent");
        cellcstyle.putAttribute("foregroundColor", "Red");
        cellcstyle.setHorizontalAlign("LEFT");
        cellcstyle.putAttribute("fontsize", jswTheme.TEXT);

        jswStyle col0style = tablestyles.makeStyle("col_0");
        col0style.putAttribute("fontStyle", Font.BOLD);
        col0style.setHorizontalAlign("RIGHT");
        col0style.putAttribute("minwidth", "true");

        jswStyle col1style = tablestyles.makeStyle("col_1");
        col1style.putAttribute("fontStyle", Font.BOLD);
        col1style.setHorizontalAlign("LEFT");
        col1style.putAttribute("width", 70);

        jswStyle col2style = tablestyles.makeStyle("col_2");
        col2style.putAttribute("horizontalAlignment", "RIGHT");
        col2style.putAttribute("FILLW", "true");
        col2style.putAttribute("foregroundColor", "Red");

        jswStyle col3style = tablestyles.makeStyle("col_3");
        col3style.putAttribute("horizontalAlignment", "RIGHT");
        col3style.putAttribute("minwidth", "true");

        return tablestyles;
    }

    public jswStyles makeTagTableStyles()
    {
        jswStyles tablestyles = jswStyles.clone("TagTableStyles", MyContacts.getTableStyles());

        jswStyle tablestyle = tablestyles.makeStyle("table");
        tablestyle.putAttribute("foregroundColor", "Green");
        tablestyle.putAttribute("borderWidth", "2");
        tablestyle.putAttribute("borderColor", jswTheme.BORDER);

        jswStyle cellstyle = tablestyles.makeStyle("cell");
        cellstyle.putAttribute("foregroundColor", jswTheme.ACCENT);
        cellstyle.putAttribute("borderWidth", "1");
        cellstyle.putAttribute("borderColor", jswTheme.CELLBORDER);
        cellstyle.setHorizontalAlign("LEFT");
        cellstyle.putAttribute("fontsize", jswTheme.TEXT);

        jswStyle cellcstyle = tablestyles.makeStyle("cellcontent");
        // cellcstyle.putAttribute("backgroundColor", "xtransparent");
        cellcstyle.putAttribute("foregroundColor", jswTheme.ACCENT);
        cellcstyle.setHorizontalAlign("LEFT");
        cellcstyle.putAttribute("fontsize", jswTheme.TEXT);

        jswStyle col0style = tablestyles.makeStyle("col_0");
        col0style.putAttribute("fontStyle", Font.BOLD);
        // col0style.putAttribute("backgroundColor", "Yellow");
        col0style.putAttribute("minwidth", 1);
        col0style.putAttribute("width", "50");

        jswStyle tabletyle = tablestyles.makeStyle("table");
        tabletyle.putAttribute("foregroundColor", "Green");
        tabletyle.putAttribute("borderWidth", "2");
        tabletyle.putAttribute("borderColor", jswTheme.BORDER);

        jswStyle col3style = tablestyles.makeStyle("col_1");
        col3style.putAttribute("horizontalAlignment", "RIGHT");
        col3style.putAttribute("FILLW", "true");

        return tablestyles;
    }

    public void makeEditPanel()
    {
        this.removeAll();
        // editing the contact itself (its name, or DELETE) leaves nothing else
        // to click until UPDATE or CANCEL: the details show without their Edit
        // buttons, and the links are hidden (New contact is in the top strip)
        boolean renaming = edit.equalsIgnoreCase("editid");
        mcContact selcontact = MyContacts.selbox.getSelcontact();
        //setBackground(new Color(0, 0, 0, 0));
        setBackground(background);
        jswHorizontalPanel idbox = new jswHorizontalPanel("idbox", false);
        add(" fillW ", idbox);
        jswLabel idpanel1 = new jswLabel(" ");
        idbox.add(" ", idpanel1);
        idpanel1.applyStyle(panelstyles.getStyle("mediumLabel"));
        if (selcontact != null) idpanel1.setText(selcontact.getIDstr());
        else
        {
            // no contacts yet (a new database): New contact is in the top strip
            idpanel1.setText(" no contact selected ");
            this.repaint();
            this.validate();
            MyContacts.topgui.getContentPane().validate();
            return;
        }

        jswLabel idpanel2;
        jswLabel idpanel3;

        if (edit.equalsIgnoreCase("editid"))
        {
            editattributekey = "";
            String tid = selcontact.getTID();
            if (tid.equalsIgnoreCase("new contact") || tid.isEmpty())
            {
                tid = selcontact.getName();
            }

            tideditbox = new jswTextBox(this, "");
            tideditbox.setStyleAttribute("mywidth", 200);
            tideditbox.setText(tid);
            tideditbox.setEnabled(true);
            tideditbox.setStyleAttribute("width", 200);
            tideditbox.applyStyle();
            // tideditbox.applyStyle(panelstyles.getStyle("mediumLabel"));
            tagspanel = new jswLabel("tags");
            tagspanel.setText(selcontact.getTags());
            tagspanel.applyStyle();
            idbox.add("FILLW", tideditbox);
            idbox.add("FILLW", tagspanel);
            jswButton idupdate = new jswButton(this, "UPDATE", "UPDATEID");
            idbox.add("RIGHT", idupdate);
            jswButton iddelete = new jswButton(this, "DELETE", "DELETECONTACT");
            idbox.add("RIGHT", iddelete);
            jswButton idcancel = new jswButton(this, "CANCEL", "CANCEL");
            idbox.add("RIGHT", idcancel);
        } else if (edit.equalsIgnoreCase("editattribute"))
        {
            idpanel2 = new jswLabel(" ");
            idbox.add("  ", idpanel2);
            mcContact acontact = MyContacts.selbox.getSelcontact();
            if (acontact != null) idpanel2.setText(acontact.getTID());
            idpanel3 = new jswLabel(" ");
            idbox.add(idpanel3);
            if (acontact != null) idpanel3.setText(acontact.getTags());
            jswButton idcancel = new jswButton(this, "CANCEL", "CANCEL");
            idbox.add("RIGHT", idcancel);
        } else
        {
            edit = "";
            editattributekey = "";
            idpanel2 = new jswLabel("panel");
            idpanel2.applyStyle(panelstyles.getStyle("mediumLabel"));
            mcContact acontact = MyContacts.selbox.getSelcontact();
            if (acontact != null)
            {
                String atid = acontact.getTID();
                idpanel2.setText(atid);
                idpanel2.applyStyle(panelstyles.getStyle("mediumLabel"));
            }
            //String atid = acontact.getTID();
            //idpanel2 = new jswLabel(atid);
            idbox.add(" LEFT ", idpanel2);
            // idpanel2.setText(MyContacts.selbox.getSelcontact().getTID());

            idpanel3 = new jswLabel(" ");
            idbox.add(" ", idpanel3);
            if (acontact != null) idpanel3.setText(acontact.getTags());
            jswButton idedit = new jswButton(this, "Edit", "EDITID");
            idbox.add("RIGHT", idedit);
            jswButton imvcard = new jswButton(this, "Import vCard", "IMPORTVCARD");
            idbox.add("RIGHT", imvcard);
        }

        jswTable attributepanel = new jswTable(this, "attributes", tablestyles);
        attributepanel.setMarker("edittable");
        add(" FILLW ", attributepanel);
        attributepanel.removeAll();
        MyContacts.selbox.getSelcontact().fillContact();
        int row = 0;
        for (Entry<String, mcAttribute> anentry : MyContacts.selbox.getSelcontact().getAttributes().entrySet())
        {
            if (row > 40) continue;
            mcAttribute anattribute = anentry.getValue();
            String attributeroot = anattribute.getRoot();
            String attributekey = anattribute.getKey();
            String attributequalifier = anattribute.getQualifier();

            if (anattribute.isDisplaygroup("E"))
            {
                jswLabel alabel = new jswLabel(anattribute.getTypeLabel());
                attributepanel.addCell(alabel, row, 0);
                if (edit.equalsIgnoreCase("editattribute"))
                {
                    if (editattributekey.equalsIgnoreCase(attributekey))
                    {
                        atype = new jswTextBox(this, "Qualifier?");
                        atype.setText(attributequalifier);
                        atype.setEnabled(true);
                        atype.setStyleAttribute("mywidth", 90);
                        atype.setStyleAttribute("myheight", 50);
                        atype.applyStyle();
                        attributepanel.addCell(atype, " FILLW ", row, 1);
                        if (anattribute.isImage())
                        {
                            jswImage animage = new jswImage(anattribute.getValue());
                            attributepanel.addCell(animage.DisplayImage(), row, 2);
                            jswPanel imagebox = new jswVerticalPanel("title", false, false);
                            jswPanel buttonbox = new jswHorizontalPanel("Editpanel buttonbox", false);
                            jswButton idupdate = new jswButton(this, "REPLACE");
                            buttonbox.add("RIGHT", idupdate);
                            jswButton iddelete = new jswButton(this, "DELETE", "DELETEATTRIBUTE");
                            buttonbox.add("RIGHT", iddelete);
                            imagebox.add(buttonbox);
                            jswLabel imagesize = new jswLabel(" size=" + anattribute.getValue().length());
                            imagebox.add(imagesize);
                            attributepanel.addCell(imagebox, row, 3);
                        } else if (anattribute.isArray())
                        {
                            jswPanel buttonbox = new jswVerticalPanel(" button box ", false, false);
                            Map<mcfield, String> attarry = anattribute.getFieldValueMap();
                            jswTable fieldlistbox = new jswTable(this, "fieldtable", arraytablestyles);
                            // boxes left from a longer detail (an address's postcode,
                            // county...) must not be saved into this one, e.g. a name
                            Arrays.fill(attfieldeditbox, null);
                            int frow = 0;
                            for (Entry<mcfield, String> arow : attarry.entrySet())
                            {
                                mcfield rfield = arow.getKey();
                                String fkey = rfield.getKey();
                                String label = rfield.getLabel();
                                String rvalue = arow.getValue();
                                if (rvalue == null || rvalue.equals("null")) rvalue = " ";
                                // a date's month in words; either is accepted back
                                if (anattribute.isType("date") && fkey.equalsIgnoreCase("month"))
                                    rvalue = mcDateDataType.monthName(rvalue);
                                jswLabel keypanel = new jswLabel(label);
                                attfieldeditbox[frow] = new jswTextBox(this, "edbox");
                                attfieldeditbox[frow].setText(rvalue);
                                attfieldeditbox[frow].setEnabled(true);
                                attfieldeditbox[frow].setTag(fkey);
                                fieldlistbox.addCell(keypanel, frow, 0);
                                fieldlistbox.addCell(attfieldeditbox[frow], " FILLW ", frow, 1);
                                attfieldeditbox[frow].setStyleAttribute("mywidth", 200);
                                attfieldeditbox[frow].setStyleAttribute("myheight", 50);
                                attfieldeditbox[frow].applyStyle();
                                frow++;
                            }
                            fieldlistbox.setEnabled(true);
                            attributepanel.addCell(fieldlistbox, " FILLW ", row, 2);
                            jswButton idupdate = new jswButton(this, "UPDATE", "UPDATEARRAYATTRIBUTE");

                            buttonbox.add(" ", idupdate);
                            buttonbox.setStyleAttribute("verticallayoutstyle", jswLayout.MIDDLE);
                            buttonbox.applyStyle();
                            jswButton iddelete = new jswButton(this, "DELETE", "DELETEATTRIBUTE");
                            buttonbox.add(" ", iddelete);
                            if (anattribute.isType("address"))
                            {
                                jswButton idimport = new jswButton(this, "IMPORT", "IMPORTADDRESS");
                                buttonbox.add(" ", idimport);
                            }
                            attributepanel.addCell(buttonbox, row, 3);
                        } else if (anattribute.isType("textlist"))
                        {
                            jswPanel buttonbox = new jswVerticalPanel("title", false, false);
                            Set<String> attarry = anattribute.getTags();
                            jswTable fieldlistbox = new jswTable(this, "tagtable", tagtablestyles);
                            int frow = 0;
                            jswLabel keypanel = new jswLabel("new");

                            fieldlistbox.addCell(keypanel, frow, 0);
                            // Enter in the box adds the tag, as the ADD TAG button does
                            newtagpanel = new jswTextBox(this, "new tag", 100, "INSERTTAG");
                            newtagpanel.setText("");
                            newtagpanel.setEnabled(true);
                            fieldlistbox.addCell(newtagpanel, " FILLW ", frow, 1);
                            frow++;
                            tagcheckbox = new jswCheckbox[attarry.size() + 1];
                            for (String arow : attarry)
                            {
                              //  tagcheckbox[frow] = new jswCheckbox(this, "");

                                tagcheckbox[frow] = new jswCheckbox(this, "", "tag:"+frow);
                                tagcheckbox[frow].setTag(arow);
                                if(selectedtag== frow)tagcheckbox[frow].setSelected(true);
                                fieldlistbox.addCell(tagcheckbox[frow], " WIDTH=100 ", frow, 0);
                                jswLabel keylabel = new jswLabel(arow);
                                fieldlistbox.addCell(keylabel, frow, 1);
                                frow++;
                            }
                            if (frow == 1)
                            {
                                jswLabel keypanel2 = new jswLabel("");
                                fieldlistbox.addCell(keypanel2, frow, 1);
                            }
                            fieldlistbox.setEnabled(true);
                            attributepanel.addCell(fieldlistbox, " FILLW ", row, 2);
                            jswButton idupdate = new jswButton(this, "ADD TAG", "INSERTTAG");
                            buttonbox.add("RIGHT", idupdate);
                            if (frow > 2)
                            {
                                jswButton iddelete = new jswButton(this, "DELETE SELECTED", "DELETETAGS");
                                buttonbox.add("RIGHT", iddelete);
                            }
                            jswButton alldelete = new jswButton(this, "DELETE ALL", "DELETEATTRIBUTE");
                            buttonbox.add("RIGHT", alldelete);
                            attributepanel.addCell(buttonbox, row, 3);
                        } else
                        {
                            String value = shown(anattribute);
                            atteditbox = new jswTextBox(this, "Box_" + value);
                            atteditbox.setText(value);
                            atteditbox.setEnabled(true);
                            atteditbox.setStyleAttribute("mywidth", 300);
                            atteditbox.setStyleAttribute("myheight", 50);
                            atteditbox.applyStyle();
                            attributepanel.addCell(atteditbox, " FILLW ", row, 2);
                            jswPanel buttonbox = new jswHorizontalPanel("button box", false);
                            jswButton idupdate = new jswButton(this, "UPDATE", "UPDATEATTRIBUTE");
                            buttonbox.add("RIGHT", idupdate);
                            jswButton iddelete = new jswButton(this, "DELETE", "DELETEATTRIBUTE");
                            buttonbox.add("RIGHT", iddelete);
                            attributepanel.addCell(buttonbox, row, 3);
                        }
                    } else
                    {
                        jswLabel atype = new jswLabel("type");
                        atype.setText(attributequalifier);
                        attributepanel.addCell(atype, " FILLW ", row, 1);
                        if (anattribute.isImage())
                        {
                            jswImage animage = new jswImage(anattribute.getValue());
                            attributepanel.addCell(animage.DisplayImage(), row, 2);
                        } else
                        {
                            String value = shown(anattribute);
                            attributepanel.addCell(new jswLabel(value), row, 2);
                        }
                        jswPanel buttonbox = new jswVerticalPanel("title", false, false);
                        jswButton idedit = new jswButton(this, "Edit", "EDITATTRIBUTE:" + attributekey);
                        buttonbox.add(idedit);
                        // jswLabel imagesize = new jswLabel(
                        // " size=" + anattribute.getValue().length());
                        // buttonbox.setBackground(Color.pink);
                        attributepanel.addCell(buttonbox, row, 3);
                    }
                } else
                {
                    jswLabel atype = new jswLabel("type");
                    atype.setText(attributequalifier);
                    // atype.setEnabled(false);
                    attributepanel.addCell(atype, " FILLW ", row, 1);
                    if (anattribute.isImage())
                    {
                        jswImage animage = new jswImage(anattribute.getValue());
                        // animage.setHeight
                        attributepanel.addCell(animage.DisplayImage(), row, 2);

                    } else
                    {
                        String value = shown(anattribute);
                        jswLabel alabel2 = new jswLabel(value);
                        attributepanel.addCell(alabel2, " FILLW ", row, 2);
                    }
                    // the Edit button comes below, and only outside the
                    // contact's own edit (its name and DELETE), until CANCEL
                }

                if (edit.equalsIgnoreCase(""))
                {
                    jswButton idedit = new jswButton(this, "Edit", "EDITATTRIBUTE:" + attributekey);
                    attributepanel.addCell(idedit, row, 3);
                } else if (edit == "editattribute")
                {

                }
                row++;
            }
        }
        if (edit.equalsIgnoreCase(""))
        {
            jswHorizontalPanel newattributepanel = new jswHorizontalPanel();
            newlabel = new jswDropDownBox(null, "Select:", "something");
            // the types in display order, by label, starting at the one this
            // contact lacks that most contacts have
            newtypekeys = mcAttributeTypes.editableList();
            newtypelabels = new ArrayList<String>();
            for (String key : newtypekeys) newtypelabels.add(mcAttributeTypes.labelOf(key));
            Set<String> has = new HashSet<String>();
            for (Entry<String, mcAttribute> anentry : MyContacts.selbox.getSelcontact().getAttributes().entrySet())
                has.add(anentry.getValue().getRoot());
            String suggested = mcAttributeTypes.suggestedNew(newtypekeys, has, mcAttributeTypes.usage());
            newlabel.setEnabled(false);
            newlabel.addList(newtypelabels);
            if (suggested != null) newlabel.setSelected(mcAttributeTypes.labelOf(suggested));
            newlabel.setEnabled(true);
            newattributepanel.add(" WIDTH=200 ", newlabel);
            jswPanel buttonbox = new jswHorizontalPanel();
            jswButton idupdate = new jswButton(this, "CREATE NEW ATTRIBUTE");
            buttonbox.add("RIGHT", idupdate);
            newattributepanel.add("RIGHT", buttonbox);
            add(" FILLW ", newattributepanel);
        }

        mcAttributes relationslist = selcontact.selectLinkToAttributes("related");
        if (!renaming && relationslist != null)
        {
            jswVerticalPanel relationspanel = makeLinkToPanel(relationslist, "related", "Related to");
            add(relationspanel);
        }

        mcAttributes memberstlist = selcontact.selectLinkToAttributes("hasmember");
        if (!renaming && memberstlist != null)
        {
            jswVerticalPanel memberspanel = makeLinkToPanel(memberstlist, "hasmember", "Has Members");
            add(memberspanel);
        }

        mcAttributes orglist = selcontact.selectLinkToAttributes("memberof");
        if (!renaming && orglist != null)
        {
            jswVerticalPanel orgpanel = makeLinkToPanel(orglist, "memberof", "Member Of");
            add(orgpanel);
        }

        mcAttributes relatedlist = selcontact.selectLinkFromAttributes("related");

        if (!renaming && relatedlist != null)
        {
            jswVerticalPanel linkfrompanel = makeLinkedFromPanel(relatedlist, "related", "Related to, not yet reflected",
                    "These contacts list this one as a relation, but it does not list them. REFLECT adds the link here and asks what the relationship is from this side.");
            add(linkfrompanel);
        }

        mcAttributes linkedmemberlist = selcontact.selectLinkFromAttributes("memberof");
        if (!renaming && linkedmemberlist != null)
        {
            jswVerticalPanel linkfrompanel = makeLinkedFromPanel(linkedmemberlist, "memberof", "Has Members, not yet reflected",
                    "These contacts say they are members of this one, but it does not list them as members. REFLECT adds them to Has Members.");
            add(linkfrompanel);
        }

        mcAttributes linkedorglist = selcontact.selectLinkFromAttributes("hasmember");
        if (!renaming && linkedorglist != null)
        {
            jswVerticalPanel linkfrompanel = makeLinkedFromPanel(linkedorglist, "hasmember", "Member Of, not yet reflected",
                    "These contacts list this one as a member, but it does not say it belongs to them. REFLECT adds them to Member Of.");
            add(linkfrompanel);
        }




        if (edit.equalsIgnoreCase(""))
        {
            add(new jswLabel(" Make this contact a member of a group or family, or note a relationship"));
            jswHorizontalPanel newmemberpanel = new jswHorizontalPanel("newmember", false);
            //newmemberpanel.setTrace(true);
            newmemberpanel.applyStyle(panelstyles.getStyle("borderstyle"));
            linkselect = new jswDropDownBox(null, edattributename);
            Vector<String> llist = new Vector<String>();
            llist.add("memberof");
            llist.add("hasmember");
            llist.add("related");
            linkselect.addList(llist);
            newmemberpanel.add(" LEFT ", linkselect);
            linkselect.setStyleAttribute("mywidth", 120);
            linkselect.applyStyle();
            parentselect = new jswDropDownContactBox(null, "Select Contact", false);
            parentselect.addList(MyContacts.selbox.getAllcontactlist().makeOrderedContactsVector());
            parentselect.setPlaceholder("Choose group, family or person");
            newmemberpanel.add("  ", parentselect);// paul to fix
            parentselect.setStyleAttribute("mywidth", 300);
            parentselect.setBorder(BorderFactory.createEmptyBorder()); // or its border squeezes the list
            parentselect.applyStyle();
            // the relationship for a related link; Enter adds the link
            atteditbox = new jswTextBox(this, "qualifier", 250, "ADDLINK");
            atteditbox.setEnabled(true);
            newmemberpanel.add("  ", atteditbox);
            jswPanel buttonbox = new jswHorizontalPanel();
            jswButton addmember = new jswButton(this, "ADD AS LINK", "ADDLINK");
            buttonbox.add("RIGHT", addmember);
            newmemberpanel.add("RIGHT", buttonbox);
            add(" FILLW ", newmemberpanel);
        }
        this.repaint();
        this.validate();
        //MyContacts.topgui.refreshView();
        MyContacts.topgui.getContentPane().validate();
    }

    // a date's month is 1-12 or a month's name, its day 1-31 and its year
    // a number; says what is wrong if not
    // true, after saying so, if the contact already has another of this type with that qualifier
    private boolean qualifierTaken(mcContact contact, String qualifier)
    {
        String root = edattribute.getRoot();
        String key = qualifier.isEmpty() ? root : root + "/" + qualifier;
        if (key.equalsIgnoreCase(edattribute.getKey())) return false;
        for (Entry<String, mcAttribute> anentry : contact.getAttributes().entrySet())
        {
            mcAttribute other = anentry.getValue();
            if (other != null && other != edattribute && other.getKey().equalsIgnoreCase(key))
            {
                String called = qualifier.isEmpty() ? "with no qualifier" : "called " + qualifier;
                JOptionPane.showMessageDialog(this, "This contact already has a " + edattribute.getTypeLabel()
                        + " " + called + ".\nChange or delete that one first.");
                return true;
            }
        }
        return false;
    }

    private boolean validDate(Map<String, String> fields)
    {
        String month = fields.getOrDefault("month", "").trim();
        String day = fields.getOrDefault("day", "").trim();
        String year = fields.getOrDefault("year", "").trim();
        String problem = !month.isEmpty() && mcDateDataType.month(month) == null
                ? "The month should be 1 to 12, or its name, such as March or Mar."
                : !day.isEmpty() && !(day.matches("\\d{1,2}") && Integer.parseInt(day) >= 1 && Integer.parseInt(day) <= 31)
                ? "The day should be 1 to 31."
                : !year.isEmpty() && !year.matches("\\d{4}") ? "The year should have four figures, such as 1946."
                : null;
        if (problem != null) JOptionPane.showMessageDialog(this, problem, "Date", JOptionPane.WARNING_MESSAGE);
        return problem == null;
    }
}
