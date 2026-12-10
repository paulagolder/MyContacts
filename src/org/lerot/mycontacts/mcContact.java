package org.lerot.mycontacts;

import ezvcard.VCard;
import ezvcard.property.StructuredName;
import org.apache.commons.text.StringEscapeUtils;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.File;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.Map.Entry;

public class mcContact extends mcDataObject implements Comparable<mcContact>
{

    mcAttributes attributes = null;
    String TID = "new contact";
    // the contact's id in the database a backup came from (CID='...')
    int backupCID = -1;
    Timestamp update = null;
    List<String> noprintlist = new ArrayList<String>();
    String user = null;
    private int CID = 0;
    private String tags = null;
    private String kind = null;

    public mcContact()
    {
        super();
        attributes = new mcAttributes();
        noprintlist.add("kind");
        noprintlist.add("tid");
    }

    public mcContact(int id)
    {
        super();
        setCID(id);
        attributes = new mcAttributes();
    }

    public mcContact(mcImportContact impcontact)
    {
        setCID((new mcContacts()).getNewID());
        String fn = "";
        attributes = new mcAttributes();
        for (Entry<String, mcImportAttribute> arec : impcontact.getAttributes()
                .entrySet())
        {
            mcImportAttribute imatt = arec.getValue();
            String aroot = imatt.getRoot();
            String aqual = imatt.getQualifier();
            if (aroot.equalsIgnoreCase("tid"))
            {
                TID = imatt.getValue();
            }
            if (aroot.equalsIgnoreCase("name"))
            {
                fn = imatt.getValue();
            }
            mcAttribute newatt = createAttribute(aroot, aqual);
            newatt.getAttributevalue().setValue(imatt.getValue(), "now");
            attributes.put(newatt);
        }
        if ((TID == null || TID.isEmpty()) && !fn.isEmpty())
        {
            TID = fn;
            mcAttribute newatt = createAttribute("tid", "");
            newatt.getAttributevalue().setValue(fn, "now");
            attributes.put(newatt);
        }
    }

    public mcContact(mcContact impcontact)
    {
        setCID((new mcContacts()).getNewID());
        // keep the contact's own list name (from a backup's tid='...'), which
        // may differ from the formal name, e.g. a nickname
        if (impcontact.getTID() != null && !impcontact.getTID().isBlank()) TID = impcontact.getTID();
        String fn = "";
        attributes = new mcAttributes();
        for (Entry<String, mcAttribute> arec : impcontact.getAttributes()
                .entrySet())
        {
            mcAttribute imatt = arec.getValue();
            String aroot = imatt.getRoot();
            String aqual = imatt.getQualifier();
            if (aroot.equalsIgnoreCase("tid"))
            {
                TID = imatt.getValue();
            }
            if (aroot.equalsIgnoreCase("name"))
            {
                fn = imatt.getValue();
            }
            mcAttribute newatt = createAttribute(aroot, aqual);
            newatt.getAttributevalue().setValue(imatt.getValue(), "now");
            attributes.put(newatt);
        }
        if (TID.equalsIgnoreCase("New Contact"))
        {
            String temptid = impcontact.getName();
            TID = temptid;
        }
        if ((TID == null || TID.isEmpty()) && !fn.isEmpty())
        {
            TID = fn;
            mcAttribute newatt = createAttribute("tid", "");
            newatt.getAttributevalue().setValue(fn, "now");
            attributes.put(newatt);
        }
    }

    public static mcContact getContact(String idstr)
    {
        mcContact acontact = new mcContact();
        acontact.setID(Integer.valueOf(idstr));
        if (acontact.getCID() > 0)
        {
            acontact.fillContact();
            return acontact;
        }
        return null;
    }

    public static String makeIDstr(String id)
    {
        return mcUtilities.makeIDstr(id);
    }

    public void addMember(String vstr, mcContact selcontact)
    {
        mcAttribute matt = createAttribute(vstr, "");
        matt.getAttributevalue().setValue(selcontact.getTID(), "now");
    }

    @Override
    public int compareTo(mcContact othercontact)
    {
        return Objects.compare(TID, othercontact.TID,
                Comparator.nullsFirst(Comparator.naturalOrder()));
    }

    public boolean containsValue(String testvalue)
    {
        String tid = getTID();
        if (mcUtilities.containedBy(testvalue, tid))
        {
            return true;
        }
        for (Entry<String, mcAttribute> anat : attributes.entrySet())
        {
            mcAttribute anattribute = anat.getValue();
            if (anattribute.containsValue(testvalue))
            {
                return true;
            }
        }
        return false;

    }


    public boolean containsMatchingAttribute(mcAttribute  anattribute)
    {
       String inroot = anattribute.getRoot();
       String invalue = anattribute.getValue();
        for (Entry<String, mcAttribute> anat : attributes.entrySet())
        {
            mcAttribute testattribute = anat.getValue();
            if (testattribute.getRoot().equalsIgnoreCase(inroot) && testattribute.containsValue(invalue))
            {
                return true;
            }
        }
        return false;

    }

    public mcAttribute createAttribute(String attroot, String attqual, boolean canreplace)
    {
        String root = attroot;
        String qualifier = attqual;
        mcAttribute oldatt = getAttribute(attroot, qualifier);
        if (!canreplace && oldatt != null) return null;
        int k = 1;
        while (oldatt != null)
        {
            qualifier = "alt" + k;
            oldatt = getAttribute(root, qualifier);
            k++;
        }
        mcAttribute newatt = new mcAttribute(getCID(), root, qualifier);
        attributes.put(newatt);
        return newatt;
    }

    public mcAttribute createAttribute(String attroot, String attqual)
    {
        return createAttribute(attroot, attqual, false);
    }

    public mcAttribute xcreateAttribute(String root, String qualifier,
                                        String value)
    {
        mcAttribute newatt = createAttribute(root, qualifier);
        newatt.setValue(value, "now");
        return newatt;
    }

    private void xcreateAttribute(String aroot, String aqual, String avalue,
                                  String updated)
    {
        mcAttribute newatt = createAttribute(aroot, aqual);
        newatt.setValue(avalue, updated);
    }

    public void deleteAttributebyKey(String attkey)
    {
        int id = this.getCID();
        String[] part = mcUtilities.parseLabel(attkey.toLowerCase());
        doDelete("attributeValues", " cid=? and root = ? and qualifier = ? ;",
                id, part[0], part[1]);
        System.out.println(
                " deleting attribute from  " + this.TID + " " + attkey);
        attributes.remove(attkey);
    }

    public void deleteContact()
    {
        int id = this.getCID();
        MyContacts.selbox.remove(this);
        doDelete("attributeValues", " cid=" + id);
        System.out.println(" deleting contact  " + this.TID);
    }

    public void disconnectContact(mcContact selcontact)
    {

        // paul fix
        // doDelete("memberof", " parentid = " + this.CID + " and memberid = "
        // + selcontact.CID);
        // this.fillMembers();
        // selcontact.fillMembers();
    }

    public void fillContact()
    {
        int id = this.getCID();
        attributes = (new mcAttributes()).getAttributes(id);
        if (attributes == null)
        {
            System.out.println(" no attributes for contact " + id + " +TID");
        }

    }

    public Map<String, mcAttribute> filterAttributes(String filter)
    {
        Map<String, mcAttribute> result = new HashMap<String, mcAttribute>();
        for (Entry<String, mcAttribute> anat : attributes.entrySet())
        {
            mcAttribute anattribute = anat.getValue();
            if (filter == null)
            {
                result.put(anattribute.getKey(), anattribute);

            } else if (anattribute.getKey().contains(filter))
            {
                result.put(anattribute.getKey(), anattribute);
            }

        }
        return result;
    }

    /*
     * The contact's own address or, if it has none (or only an empty one),
     * that of a group it is a member of, following the groups up as far as
     * needed: a girlfriend who is a member of Sam, who is a member of
     * Tim & Claire, has Tim & Claire's address. Null if none is found.
     */
    public mcAttribute getAddress()
    {
        return getAddress(new HashSet<Integer>());
    }

    private mcAttribute getAddress(Set<Integer> seen)
    {
        if (!seen.add(getCID())) return null; // a loop of groups
        mcAttribute own = getAttributebyKey("address");
        if (hasAddressLines(own)) return own;
        for (Entry<String, mcAttribute> entry : attributes.entrySet())
        {
            mcAttribute link = entry.getValue();
            if (!link.getRoot().equalsIgnoreCase("memberof")) continue;
            mcContact group;
            try
            {
                group = getContact(String.valueOf(Integer.parseInt(link.getValue().trim())));
            } catch (RuntimeException e)
            {
                continue;
            }
            mcAttribute found = group == null ? null : group.getAddress(seen);
            if (found != null) return found;
        }
        return null;
    }

    // an address with at least one line filled in ("{ }" has none)
    private static boolean hasAddressLines(mcAttribute address)
    {
        if (address == null || address.isEmpty()
                || !(address.getDataType() instanceof mcAddressDataType type)) return false;
        String block = type.getBlockFormattedValue(address.getValue(), "\n", false);
        return block != null && !block.isBlank();
    }

    public mcAttribute getAttribute(String attroot, String qualifier)
    {

        mcAttribute foundatt = attributes.find(attroot, qualifier);
        return foundatt;
    }

    public mcAttribute getAttributebyKey(String atkey)
    {
        return attributes.find(atkey);
    }

    public mcAttributes getAttributes()
    {
        if (attributes == null || attributes.size() == 0)
        {
            attributes = (new mcAttributes()).getAttributes(this.getCID());
        }
        return attributes;
    }

    public void setAttributes(mcAttributes attributes)
    {
        this.attributes = attributes;
    }

    public Map<String, mcAttribute> getAttributesbyKey(String attkey)
    {
        Map<String, mcAttribute> result = new HashMap<String, mcAttribute>();
        for (Entry<String, mcAttribute> anat : attributes.entrySet())
        {
            mcAttribute anattribute = anat.getValue();
            if (attkey.equalsIgnoreCase(anattribute.getKey()))
            {
                result.put(anattribute.getKey(), anattribute);
            }
        }
        return result;
    }

    public Map<String, mcAttribute> getAttributesbyRoot(String attroot)
    {
        Map<String, mcAttribute> result = new HashMap<String, mcAttribute>();
        for (Entry<String, mcAttribute> anat : attributes.entrySet())
        {
            mcAttribute anattribute = anat.getValue();
            if (attroot.equalsIgnoreCase(anattribute.getRoot()))
            {
                result.put(anattribute.getKey(), anattribute);
            }
        }
        return result;
    }

    public String getAttributeValue(String root, String qual)
    {
        mcAttribute anatt = attributes.get(root + "/" + qual);
        if (anatt == null) return null;
        String attvalue = anatt.getValue();
        return attvalue;
    }

    public String getAttributeValuebyKey(String attkey)
    {
        String[] part = mcUtilities.parseLabel(attkey);
        return getAttributeValue(part[0], part[1]);
    }

    public Vector<String> getAttributeValues(String attkey)
    {
        Vector<String> result = new Vector<String>();
        int k = 0;
        for (Entry<String, mcAttribute> anat : attributes.entrySet())
        {
            mcAttribute anattribute = anat.getValue();
            if (attkey.equalsIgnoreCase(anattribute.getKey()))
            {
                result.add(anattribute.getFormattedValue());
                k++;
            } else if (attkey.equalsIgnoreCase(anattribute.getRoot()))
            {
                result.add(anattribute.getFormattedValue());
                k++;
            }
        }
        if (k > 0)
            return result;
        else
            return null;
    }

    public mcContact getContact(int id)
    {

        mcContact acontact = new mcContact();
        acontact.setID(id);
        if (acontact.getCID() > 0)
        {
            acontact.fillContact();
            return acontact;
        }
        return null;
    }

    public int getID()
    {
        return this.getCID();
    }

    public void setID(int iD)
    {
        setCID(iD);
    }

    public String getIDstr()
    {
        return mcUtilities.makeIDstr(this.getCID());
    }

    public String getSimpleIDstr()
    {

        return "" + this.getCID();
    }

    private String getlastupdate()
    {
        String lastupdate = null;
        for (Entry<String, mcAttribute> arec : attributes.entrySet())
        {
            mcAttribute imatt = arec.getValue();
            String updatedt = imatt.getAttributevalue().getUpdate();
            if (lastupdate == null) lastupdate = updatedt;
            if (lastupdate != null && updatedt != null)
            {
                if (lastupdate.compareTo(updatedt) < 0) lastupdate = updatedt;
            }
        }
        return lastupdate;
    }

    public String getName()
    {
        String name = TID;
        mcAttribute nameat = attributes.find("name");
        if (nameat != null) name = nameat.getFormattedValue();
        return name;
    }

    public String getEmail()
    {
        mcAttribute emailat = attributes.find("email");
        if (emailat != null)
            return emailat.getFormattedValue();
        else
            return null;
    }

    public String getName(String fmt)
    {
        String name = TID;
        mcAttribute nameat = attributes.find("name");
        String fname = null;
        if (nameat != null) fname = nameat.getFormattedValue(fmt).trim();
        if (fname != null && !fname.isEmpty()) name = fname;
        // else fname = getAttributebyKey("email").getValue();
        return name;
    }

    public String getPosition()
    {
        mcAttribute posit = attributes.find("position");
        if (posit != null) return posit.getValue();
        return null;
    }

    public Set<String> getTagList()
    {
        mcAttribute tagat = getAttributebyKey("tags");
        if (tagat == null) return null;
        Set<String> tags = mcTagListDataType.getTags(tagat);
        return tags;
    }

    public String getTags()
    {
        return tags;
    }

    public void setTags(String tags)
    {
        this.tags = tags;
    }

    public String getTID()
    {
        // if(TID=="new contact" && getAttributebyKey("email")!= null) return
        // getAttributebyKey("email").getValue();
        // else
        return TID;
    }

    public void setTID(String tID)
    {
        TID = tID;
    }

    public Timestamp getUpdate()
    {
        return update;
    }

    public void setUpdate(Timestamp update)
    {
        this.update = update;
    }

    public String getUser()
    {
        return user;
    }

    public void setUser(String user)
    {
        this.user = user;
    }

    public boolean hasAttributeByValue(String root, String qualifier, String value)
    {
        System.out.println("looking for:" + getID() + ":" + root + ":" + qualifier + ":" + value);
        for (Entry<String, mcAttribute> anat : attributes.entrySet())
        {
            mcAttribute anattribute = anat.getValue();
            String aroot = anattribute.getRoot();
            String aqual = anattribute.getQualifier();
            String avalue = anattribute.getValue();
            if (value.equalsIgnoreCase(avalue) && root.equalsIgnoreCase(aroot) && qualifier.equalsIgnoreCase(aqual))
            {
                System.out.println("found");
                return true;
            }
        }
        System.out.println("not found");
        return false;
    }

    public boolean hasTag(String atag)
    {
        mcAttribute tagat = getAttributebyKey("tags");
        if (tagat == null) return false;
        mcDataType dt = tagat.getDataType();

        return dt.valueContained(tagat.getValue(), atag);

    }

    public void insertAttribute(String root)
    {
        mcAttribute newatt = new mcAttribute(getCID(), root);
        newatt.dbinsertAttribute();
    }

    public void insertAttribute(String newroot, String newqual)
    {
        mcAttribute newatt = new mcAttribute(getCID(), newroot);
        newatt.dbinsertAttribute();
    }

    /*
     * Save this contact as a new contact and return its id (-1 on failure).
     * Keeps an id already reserved for this contact (e.g. by the import
     * constructors) unless that id is already in use; otherwise reserves a
     * new one. The contact's own id is set to the one used.
     */
    public int insertNewContact()
    {
        int[] nid = { getCID() };
        boolean saved = ds().transaction(() ->
        {
            if (nid[0] <= 0 || !doQuery("select 1 from attributeValues where cid = ? limit 1",
                    nid[0]).isEmpty())
                nid[0] = (new mcContacts()).getNewID();
            String query = "insert into attributeValues(cid, root,qualifier,value )  values(?, ?,?,?)";
            String[][] rows = { { "tid", getTID() }, { "tags", "newcontact" }, { "name", getTID() } };
            try (PreparedStatement st = conn().prepareStatement(query))
            {
                for (String[] row : rows)
                {
                    st.setInt(1, nid[0]);
                    st.setString(2, row[0]);
                    st.setString(3, "");
                    st.setString(4, row[1]);
                    st.executeUpdate();
                }
            } catch (SQLException e)
            {
                mcDataObject.sqlError(e);
            }
        });
        if (!saved) return -1;
        setCID(nid[0]);
        return nid[0];
    }

    public boolean isList()
    {
        return tags.endsWith("list");
    }

    void load(Map<String, String> inmap)
    {
        if (inmap.containsKey("cid")) setCID(Integer.valueOf(inmap.get("cid")));
        if (inmap.containsKey("tid")) TID = inmap.get("tid");
        // if (inmap.containsKey("name")) name = inmap.get("name");
        // if (inmap.containsKey("type")) kind = inmap.get("kind");
        if (inmap.containsKey("user")) user = inmap.get("user");
    }

    void load(ResultSet inmap)
    {
        try
        {
            setCID(inmap.getInt("cid"));
            TID = inmap.getString("tid");
            user = inmap.getString("user");
            update = inmap.getTimestamp("update");
        } catch (SQLException e)
        {

        }

    }

    public void loadXML(Element ct, int contactnumber)
    {
        NodeList nl = ct.getElementsByTagName("attribute");
        if (nl != null && nl.getLength() > 0)
        {
            loadXML_b(ct, contactnumber);
        } else
            loadXML_a(ct, contactnumber);
    }

    public void loadXML_a(Element ct, int contactnumber)
    {
        // a backup writes tid, kind and CID; files from the Export page of
        // earlier versions wrote id and type, and no CID
        TID = ct.hasAttribute("tid") ? ct.getAttribute("tid") : ct.getAttribute("id");
        CID = ct.getAttribute("CID").matches("\\d+") ? Integer.parseInt(ct.getAttribute("CID")) : -1;
        backupCID = CID;
        kind = ct.hasAttribute("kind") ? ct.getAttribute("kind") : ct.getAttribute("type");
        String updatetext = ct.getAttribute("updated");
        try
        {
            SimpleDateFormat dateFormat = new SimpleDateFormat(
                    "yyyy-MM-dd hh:mm:ss.SSS");
            Date parsedDate = dateFormat.parse(updatetext);
            update = new Timestamp(parsedDate.getTime());
        } catch (Exception e)
        {
            update = null;
        }
        setCID(contactnumber);
        NodeList nl = ct.getChildNodes();

        for (int i = 0; i < nl.getLength(); i++)
        {
            if (nl.item(i).getNodeType() == Node.ELEMENT_NODE)
            {
                Node at = (nl.item(i));
                mcAttribute anatt = mcAttribute.attribute_a_fromXML(at);
                //anatt.loadXML(at);
                //	System.out.println(" loaded attribute :" + anatt.toXML());
                attributes.put(anatt);
            }
        }

    }

    public void loadXML_b(Element ct, int contactnumber)
    {
        TID = ct.getAttribute("tid");
        String updatetext = ct.getAttribute("updated");
        try
        {
            SimpleDateFormat dateFormat = new SimpleDateFormat(
                    "yyyy-MM-dd hh:mm:ss.SSS");
            Date parsedDate = dateFormat.parse(updatetext);
            update = new Timestamp(parsedDate.getTime());
        } catch (Exception e)
        {
            update = null;
        }
        setCID(contactnumber);

        NodeList nl = ct.getChildNodes();
        if (nl != null && nl.getLength() > 0)
        {
            for (int i = 0; i < nl.getLength(); i++)
            {
                if (nl.item(i).getNodeType() == Node.ELEMENT_NODE)
                {
                    Node at = (nl.item(i));
                    mcAttribute anatt = mcAttribute.attribute_b_fromXML(at);
                    //anatt.loadValueXML(at);
                    attributes.put(anatt);
                }
            }
        }
    }

    public String makeBlockAddress(String string)
    {

        return string;
    }

    public String makeBlockAddress(String sep, boolean showuk)
    {
        String ostr = "";
        String fmt = "Title Fn Mn Sn ";
        String name = getName(fmt);
        if (!name.trim().isEmpty()) ostr += name + sep;
        String position = getPosition();
        if (position != null) ostr += position + sep;
        mcAttribute address = getAddress();

        if (address != null && !address.isEmpty())
        {
            ostr += ((mcAddressDataType) address.getDataType())
                    .getBlockFormattedValue(address.getValue(), sep, showuk);
        } else
        {
            System.out.println(" mcc no address for :" + this);
            // ostr = null;
        }

        return ostr;
    }

    public boolean matches(mcContact existingcontact)
    {
        String importid = getTID();
        String existingtid = existingcontact.getTID();
        if (!importid.equalsIgnoreCase(existingtid)) return false;
        String importtype = getKind();
        String existingtype = existingcontact.getKind();
        if (!importtype.equalsIgnoreCase(existingtype)) return false;
        for (Entry<String, mcAttribute> entry : attributes.entrySet())
        {
            mcAttribute importedgatt = entry.getValue();
            mcAttribute existingatt = existingcontact
                    .getAttributebyKey(importedgatt.getKey());
            if (existingatt == null)
            {
                System.out.println(" new attribute ");
                System.out.println(importedgatt.toXML());
                return false;
            } else if (!importedgatt.matches(existingatt))
            {
                if (importedgatt.moreRecentThan(existingatt))
                {
                    System.out.println(" newer attribute mismatch");
                    System.out.println(importedgatt.toXML());
                    System.out.println(existingatt.toXML());
                    return false;
                }
            }
        }
        return true;
    }

    public int mergeContact(mcContact fcontact)
    {
        int unmatched = 0;
        for (Entry<String, mcAttribute> anentry : fcontact.attributes
                .entrySet())
        {
            mcAttribute aniattribute = anentry.getValue();
            if (aniattribute != null)
            {
                if (!this.containsMatchingAttribute(aniattribute))
                {
                    updateAttributebyKey(aniattribute.getKey(),
                            aniattribute.getValue());
                    unmatched++;
                }
            }
        }
        return unmatched;
    }

    public int updateContact(mcContact importedcontact)
    {
        // int unmatched = 0;
        // Timestamp updated = getUpdate();
        // Timestamp fupdated = fcontact.getUpdate();
        int updates = 0;

        for (Entry<String, mcAttribute> anentry : importedcontact.attributes
                .entrySet())
        {
            mcAttribute importedattribute = anentry.getValue();
            if (importedattribute != null)
            {
                // String anupdated = aniattribute.getUpdate();
                String root = importedattribute.getRoot();
                String qual = importedattribute.getQualifier();
                mcAttribute oldattribute = getAttribute(root, qual);
                if (oldattribute != null)
                {
                    if (oldattribute.matches(importedattribute))
                    {
//do nothing
                    } else
                    {
                        if (importedattribute.moreRecentThan(oldattribute))
                        {
                            oldattribute.updateAttribute(importedattribute);
                            updates++;
                        }
                    }
                } else
                {
                    putAttribute(importedattribute);
                    updates++;
                }
            }
        }
        return updates;
    }

    public void putAttribute(mcAttribute newatt)
    {
        attributes.put(newatt);

    }

    public mcAttributes refreshAttributes()
    {
        attributes = (new mcAttributes()).getAttributes(this.getCID());
        return attributes;
    }

    public void removeAttributebyKey(String key)
    {
        attributes.remove(key);

    }

    public void xsetKind(String group)
    {
        // this.kind = group;
    }

    public void setUpdate()
    {

        Calendar calendar = Calendar.getInstance();
        Date now = calendar.getTime();
        Timestamp currentTimestamp = new Timestamp(
                now.getTime());
        setUpdate(currentTimestamp);
    }

    @Override
    public String toString()
    {
        String outstring = "contact :" + getCID() + " " + TID + "   ";
        return outstring;
    }

    public String toVcard()
    {
        mcMappings mappings = MyContacts.topgui.currentcon.createMappings("export",
                "Vcard");
        Vector<String> attkeys = mappings.getKeys();
        return toVcard(attkeys, mappings, false);
    }

    public String toVcard(Vector<String> attkeys, mcMappings mappings,
                          boolean owndrive)
    {
        mcContact acontact = this;
        mcAttributes attributes = acontact.getAttributes();
        String outcard = "";
        boolean isok = false;
        for (String attkey : attkeys)
        {
            mcAttribute anattribute = attributes.get(attkey);
            if (anattribute != null && anattribute.getFormattedValue() != null
                    && !anattribute.getFormattedValue().isEmpty()
                    && !attkey.equalsIgnoreCase("name"))
                isok = true;

        }

        if (isok)
        {

            // System.out.println(" Printing " + acontact + " "
            // + attributes.size());
            String nl = "\n";
            String cid = acontact.getTID();

            outcard += "BEGIN:VCARD" + nl;
            outcard += "VERSION:4.0" + nl;
            outcard += "PRODID:MYContacts.lerot/version " + MyContacts.version + nl;
            String rev = acontact.getlastupdate();
            outcard += "REV:" + rev + nl;
            if (cid == null)
            {
                mcAttribute nameatt = acontact.getAttributebyKey("name");
                if (nameatt != null) cid = nameatt.getFormattedValue();
            }
            outcard += ("FN:" + cid.toLowerCase() + nl);
            for (String attroot : attkeys)
            {
                boolean nocategory = true;
                mcAttributes anattributes = attributes.findAllbyRoot(attroot);
                if (owndrive)
                {
                    anattributes = attributes.findAllnoQualifier(attroot);
                }
                String foriegnlabel = mappings.get(attroot).toUpperCase();

                int replication = 1;
                if (foriegnlabel != null)
                {

                    for (Entry<String, mcAttribute> entry : anattributes
                            .entrySet())
                    {
                        mcAttribute anattribute = entry.getValue();
                        if (owndrive) // paul to fix with new vcardtype
                        {
                            if (foriegnlabel.contains("TYPE"))
                                foriegnlabel = "MOBILE";
                        }
                        if (foriegnlabel.contains("ENCODING=b"))
                        {

                            String rawvalue = anattribute.getValue();
                            String[] encodedlines = mcImageDataType
                                    .getVCardEncodedLines(foriegnlabel,
                                            rawvalue);
                            for (String line : encodedlines)
                            {
                                if (line != null) outcard += (line) + nl;
                            }

                        } else
                        {
                            String vvalue = anattribute.getVcardValue();
                            String vqual = anattribute.getQualifier();
                            if (vqual != null && !vqual.isEmpty())
                            {
                                if (mcUtilities.isNumeric(vqual))
                                {
                                    // vqual = "" + replication;
                                    replication++;
                                }
                                vqual = ";TYPE=" + vqual.toUpperCase();
                            }

                            if (vvalue != null && !vvalue.isEmpty()
                                    && !vvalue.equalsIgnoreCase("null"))
                            {
                                if (foriegnlabel.equalsIgnoreCase("categories"))
                                    nocategory = false;
                                outcard += (foriegnlabel + vqual + ":" + vvalue
                                        + nl);
                            }
                        }
                    }
                    if (foriegnlabel.equalsIgnoreCase("categories"))
                    {
                        if (nocategory)
                        {
                            // String vvalue = "other";
                            // outcard += (foriegnlabel + ": " + vvalue + nl);
                            // paul to fix
                        }
                    }
                }
            }
            outcard += ("END:VCARD" + nl);
            outcard += ("");
        } else
        {
            System.out.println(
                    "Not  Printing " + acontact + " " + attributes.size());
        }
        return outcard;
    }

    // the tid of the contact with this id ("000003"), from the database
    private static String tidOf(String idstr)
    {
        try
        {
            var rows = doQuery("select value from attributeValues where cid = ? and root = 'tid' and qualifier = ''",
                    Integer.parseInt(idstr.trim()));
            return rows.isEmpty() ? null : rows.get(0).get("value");
        } catch (NumberFormatException e)
        {
            return null;
        }
    }

    public String toXML(Vector<String> attkeys)
    {
        String xmlout = "<contact tid='" + StringEscapeUtils.escapeXml10(getTID())
                + "' kind='" + getKind() + "' CID='" + getID() + "'   >" + "\n";
        for (String attkey : attkeys)
        {
            mcAttributes sublist = attributes.findAllbyRoot(attkey);
            for (Entry<String, mcAttribute> anentry : sublist.entrySet())
            {
                mcAttribute anattribute = anentry.getValue();
                if (anattribute.isImage())
                {
                    System.out.println(" is image");
                    String xmlatt = anattribute.toXML();
                    xmlout += xmlatt;
                } else if (noprintlist.contains(anattribute.getRoot()))
                {
                } else if (anattribute.islink())
                {
                    // the file names the linked contact, as ids differ between
                    // databases; the import turns the name back into an id
                    String idstr = anattribute.getValue();
                    String acontacttid = tidOf(idstr);
                    if (acontacttid == null)
                        System.out.println(" not found link " + idstr);
                    else
                        xmlout += anattribute.toXML(acontacttid);

                } else
                {
                    String xmlatt = anattribute.toXML();
                    xmlout += xmlatt;
                }
            }
        }

        xmlout += "</contact>" + "\n";
        return xmlout;
    }

    private String getKind()
    {
        return "person";
    }

    public String toXCard(Vector<String> attkeys, mcMappings notusedhere)
    {
        String xmlout = "<contact id='" + StringEscapeUtils.escapeXml10(getTID())
                + "' type='" + getKind() + "'   >" + "\n";
        for (String attkey : attkeys)
        {
            mcAttribute anattribute = attributes.get(attkey);
            if (anattribute != null && !anattribute.isEmpty())
            {
                String xmlatt = anattribute.toXML();
                xmlout += xmlatt;
            }
        }

        xmlout += "</contact>" + "\n";
        return xmlout;
    }

    public mcAttribute updateAttribute(String attroot, String attqual,
                                       String newvalue)
    {
        mcAttribute anattribute = getAttribute(attroot, attqual);

        if (anattribute == null)
        {
            anattribute = createAttribute(attroot, attqual);
            attributes.put(anattribute);
        }
        anattribute.getAttributevalue().setValue(newvalue, "now");
        return anattribute;
    }

    public mcAttribute updateAttributebyKey(String editattributekey,
                                            String newattributevalue)
    {
        String[] part = mcUtilities.parseLabel(editattributekey);
        return updateAttribute(part[0], part[1], newattributevalue);
    }

    public boolean updateContact()
    {
        return ds().transaction(() ->
        {
            for (Entry<String, mcAttribute> arec : attributes.entrySet())
            {
                mcAttribute imatt = arec.getValue();
                imatt.setID(this.getID());
                if (!imatt.getRoot().equalsIgnoreCase("prodid/")
                        && !imatt.getRoot().equalsIgnoreCase("version/"))
                    imatt.dbupsertAttribute();
            }
        });
    }

    public void updateContactTID(String text)
    {
        this.TID = text;
        updateTID(text);
        System.out.println(" updating " + this.TID);
    }

    public void updateContactKIND(String newtype)
    {
        PreparedStatement st;
        String query = "update attributeValues set 'value' = ? where cid= ? and root='kind'  and qualifier= '' ";
        System.out.println(" updating " + newtype + " " + getCID() + query);
        try
        {
            getConnection();
            st = conn().prepareStatement(query);
            st.setString(1, newtype);
            st.setInt(2, getCID());
            st.executeUpdate();
            st.close();
            disconnect();
        } catch (SQLException e)
        {
            mcDataObject.sqlError(e);
        }
    }

    public boolean updateFromVcardImport(mcImportContact impcontact)
    {
        String impupdate = impcontact.getimpupdate();
        // System.out.println( " impcontact update :"+impupdate );
        // System.out.println( " current contact update :"+ update );
        boolean isupdated = false;
		/*for (Entry<String, mcImportAttribute> arec : impcontact.getAttributes()
				.entrySet())
		{
			mcImportAttribute imatt = arec.getValue();
			String aroot = imatt.getRoot();
			String aqual = imatt.getQualifier();
			String value = imatt.getValue().trim();

			// System.out.println( " import attribute " +aroot+"/"+aqual);
			mcAttributes foundatts = attributes.findAllbyRoot(aroot);

			if (foundatts == null || foundatts.size() == 0)
			{
				createAttribute(aroot, aqual, value, impupdate);
				isupdated = true;
				System.out.println(" create new attribute a " + aroot + "/ "
						+ aqual + "=" + value);
			} else
			{

				if (foundatts.matchesVcardValue(value))
				{

				} else
				{
					System.out.println(" values in " + getTID()
							+ " dont match in attributes  " + aroot);
					mcAttribute foundatt = attributes.find(aroot, aqual);
					if (foundatt != null)
					{
						String oldupdatedt = foundatt.getUpdate();
						if (oldupdatedt == null
								|| impupdate.compareTo(oldupdatedt) > 0)
						{
							foundatt.setValue(value);
							foundatt.setUpdateData(impupdate);
							System.out.println(
									" newest value used " + value + " dt "
											+ oldupdatedt + " iu " + impupdate);
							isupdated = true;
						} else
						{
							System.out
									.println(" unchged  value " + value + " dt "
											+ oldupdatedt + " iu " + impupdate);
						}
					} else
					{
						createAttribute(aroot, aqual, value, impupdate);
						isupdated = true;
						System.out.println(" create new attribute b " + aroot
								+ "/ " + aqual + "=" + value);
					}
				}
			}
		}*/
        return isupdated;
    }

    public void updateTID(String newtid)
    {

        PreparedStatement st;
        String query = "update attributeValues set 'value' = ? where cid= ? and root='tid'  and qualifier= '' ";

        try
        {
            getConnection();
            st = conn().prepareStatement(query);
            st.setString(1, newtid);
            st.setInt(2, getCID());
            st.executeUpdate();
            st.close();
            disconnect();
        } catch (SQLException e)
        {
            mcDataObject.sqlError(e);
        }
    }



    public void deleteTag(String tag)
    {

        String query = "update attributeValues set value = replace(value, ?, '')  where CID = ? and root LIKE 'tags%' ";
        PreparedStatement st;
        try
        {
            System.out.println("query =" + query + " " + tag + " " + getCID());
            getConnection();
            st = conn().prepareStatement(query);
            st.setString(1, tag);
            st.setInt(2, getCID());
            st.executeUpdate();
            st.close();
            disconnect();
        } catch (SQLException e)
        {
            mcDataObject.sqlError(e);
        }

    }

    // add a tag; false if the contact has it already
    public boolean addTag(String tag)
    {
        getAttributes();
        mcAttribute tags = getAttribute("tags", "");
        if (tags != null && mcTagListDataType.getTags(tags).contains(tag)) return false;
        if (tags == null)
        {
            tags = createAttribute("tags", "");
            tags.getAttributevalue().setValue(tag + ";", "now");
            tags.dbinsertAttribute();
        } else
        {
            tags.getAttributevalue().insertTagValues(Set.of(tag));
            tags.dbupsertAttribute();
        }
        return true;
    }

    // take a tag off; false if the contact did not have it
    public boolean removeTag(String tag)
    {
        getAttributes();
        mcAttribute tags = getAttribute("tags", "");
        if (tags == null || !mcTagListDataType.getTags(tags).contains(tag)) return false;
        tags.getAttributevalue().setValue(mcTagListDataType.deleteTags(tags.getValue(), Set.of(tag)), "now");
        tags.dbupsertAttribute();
        return true;
    }

    // a dropped vCard: add the details this contact does not have yet
    public void importVcard(VCard vcard)
    {
        mcImportVcard.mergeInto(this, vcard);
    }

    public int getBackupCID()
    {
        return backupCID;
    }

    public int getCID()
    {
        return CID;
    }

    public void setCID(int cID)
    {
        CID = cID;
    }

    // the contacts given join this one's Has Members (as the Add as link
    // button makes them); itself and those already members are left out.
    // How many were added.
    public int addMembers(Collection<mcContact> contacts)
    {
        int added = 0;
        for (mcContact acontact : contacts)
        {
            if (acontact.getCID() == getCID()) continue;
            mcAttribute newatt = createAttribute("hasmember", acontact.getIDstr(), false);
            if (newatt == null) continue;
            newatt.getAttributevalue().setValue(acontact.getIDstr(), "now");
            newatt.dbupsertAttribute();
            added++;
        }
        return added;
    }

    public mcContacts getMembers(String selector)
    {
        mcContacts list = new mcContacts();

        Map<String, mcAttribute> attributes = this
                .getAttributesbyRoot(selector);
        if (attributes.size() < 1)
        {
            return null;
        }

        for (Entry<String, mcAttribute> anentry : attributes.entrySet())
        {

            mcAttribute anattribute = anentry.getValue();
            String value = anattribute.getValue();

            mcContact linkedcontact = MyContacts.selbox.FindbyTID(value);

            if (linkedcontact != null)
            {
                list.put(linkedcontact);

            }
        }
        return list;
    }


    // links read from a backup name the linked contact; point each one at
    // that contact's id in this database instead, replacing the old row
    public void relinkcontact(mcContacts all)
    {
        List<mcAttribute> links = new ArrayList<>();
        for (Entry<String, mcAttribute> anentry : this.getAttributes().entrySet())
            links.add(anentry.getValue());
        // in two passes: a link's new id may be another link's old one, so
        // all the old rows go before any new one is written
        Map<mcAttribute, String> newids = new LinkedHashMap<>();
        for (mcAttribute anattribute : links)
        {
            if (!anattribute.islink()) continue;
            mcContact linkedcontact = all.FindbyTID(anattribute.getValue());
            if (linkedcontact == null) continue;
            newids.put(anattribute, linkedcontact.getIDstr());
            anattribute.dbdeleteAttribute();
        }
        for (Entry<mcAttribute, String> anentry : newids.entrySet())
        {
            mcAttribute anattribute = anentry.getKey();
            String id = anentry.getValue();
            if (!anattribute.getRoot().equalsIgnoreCase("related")) anattribute.setQualifier(id);
            anattribute.setValue(id, null);
            anattribute.dbupsertAttribute();
        }
    }

   public mcAttributes selectLinkToAttributes(String selector)
    {
        mcAttributes list = new mcAttributes();
        int row = 0;

            Map<String, mcAttribute> attributes = getAttributesbyRoot(selector);
            if (attributes.size() < 1)
            { return null; }
            for (Entry<String, mcAttribute> anentry : attributes.entrySet())
            {
                mcAttribute anattribute = anentry.getValue();
                String value = anattribute.getValue();
                mcContact linkedcontact = MyContacts.selbox.FindbyIDstr(value);
                if (linkedcontact != null)
                {
                    anattribute.setTag(linkedcontact.getTID());
                    list.put(anattribute);
                    row++;
                }else {
                    System.out.println(" not found " + anattribute.toString());
                }
            }
            if (row == 0)
            {
                return null;
            } else
            {
                return list;
            }


    }

    // the root of the link that matches a link of this root coming the other way
    public static String reflectRoot(String root)
    {
        if (root.equalsIgnoreCase("memberof")) return "hasmember";
        if (root.equalsIgnoreCase("hasmember")) return "memberof";
        return root.toLowerCase();
    }

    // true if this contact has a link of this root to the contact, whatever its qualifier
    public boolean hasLinkTo(String root, String idstr)
    {
        for (mcAttribute anattribute : getAttributesbyRoot(root).values())
        {
            if (idstr.equalsIgnoreCase(anattribute.getValue())) return true;
        }
        return false;
    }

    // links of this root held by other contacts that point at this one and
    // have no matching link back, or null if there are none
    public mcAttributes selectLinkFromAttributes(String selector)
    {
        mcAttributes list = new mcAttributes();
        String reflectroot = reflectRoot(selector);
        mcAttributes getlinked = (new mcAttributes())
                .FindByAttributeValue(selector, getIDstr());
        for (Entry<String, mcAttribute> anentry : getlinked.entrySet())
        {
            mcAttribute anattribute = anentry.getValue();
            String fromid = mcUtilities.makeIDstr(anattribute.getCid());
            if (hasLinkTo(reflectroot, fromid)) continue;
            mcContact linkedcontact = MyContacts.selbox.FindbyID(anattribute.getCid());
            if (linkedcontact != null) anattribute.setTag(linkedcontact.getTID());
            list.put(anattribute);
        }
        if (list.size() == 0) return null;
        return list;
    }


}
